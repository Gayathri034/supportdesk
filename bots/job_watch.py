"""Job-watch bot: finds new jobs that fit my profile and saves them to Excel.

Usage:
    python job_watch.py        # jobs from the last 24 hours are marked NEW
    python job_watch.py 48     # jobs from the last 48 hours are marked NEW

If there are fewer than 70 new jobs, it adds jobs from the last 5 days, marked "Earlier".
"""
import html
import re
import sys
from datetime import datetime, timedelta, timezone
from pathlib import Path
from zoneinfo import ZoneInfo

import requests
from openpyxl import Workbook
from openpyxl.styles import Font

# Public new-grad job lists. These cover many companies, so no names are needed.
JOB_LISTS = [
    "https://raw.githubusercontent.com/SimplifyJobs/New-Grad-Positions/dev/.github/scripts/listings.json",
    "https://raw.githubusercontent.com/vanshb03/New-Grad-2027/dev/.github/scripts/listings.json",
]
# Optional: companies to also check directly (the name in job-boards.greenhouse.io/NAME).
COMPANIES = ["databricks", "stripe", "cloudflare", "gitlab", "datadog", "mongodb"]

# Checked from top to bottom; the first match decides the role type.
ROLES = {
    "Automation / ServiceNow": ["servicenow", "automation", "rpa"],
    "AI / ML": ["machine learning", "ml engineer", "ai engineer", "ai/ml", "applied ai", "data scientist"],
    "Data": ["data engineer", "data analyst", "analytics", "business intelligence", "bi analyst",
             "bi developer", "data", "database", "sql"],
    "Software": ["software", "developer", "backend", "back end", "back-end", "full stack", "full-stack",
                 "fullstack", "frontend", "front end", "web engineer", "application engineer",
                 "devops", "cloud engineer", "programmer", "forward deployed", "full-stack engineering", "site reliability", "qa engineer", "test engineer"],
    "Support / IT": ["support engineer", "support analyst", "support specialist", "technical support",
                     "application support", "it support", "help desk", "systems analyst", "system analyst",
                     "business analyst", "solutions analyst", "information systems", "it analyst", "technology analyst", "solutions engineer"],
}
SKIP = ["senior", "sr", "staff", "principal", "lead", "manager", "director", "intern", "internship",
        "iii", "iv", "phd", "data center", "data entry", "annotator", "hardware", "mechanical", "electrical"]
# Defense work often needs U.S. citizenship, so these get a warning instead of being hidden.
DEFENSE = ["general dynamics", "l3harris", "lockheed", "northrop", "raytheon", "rtx", "bae systems", "leidos",
           "hii", "boeing", "booz allen", "caci", "saic", "peraton", "anduril", "honeywell aerospace"]
MAX_YEARS = 2
MAX_JOBS = 70
FILL_HOURS = 120  # on slow days, fill up with jobs from the last 5 days
MY_TIME = ZoneInfo("America/New_York")

NO_VISA = re.compile(
    r"(u\.?s\.? citizen|security clearance|no (visa )?sponsorship"
    r"|(not|unable to|cannot|can't) (be able to |able to )?(offer |provide )?(visa )?sponsor"
    r"|without (the need for )?(visa |employer )?sponsorship)", re.I)
YES_VISA = re.compile(r"(will sponsor|sponsorship (is )?available|we (do )?sponsor|offers? (visa )?sponsorship)", re.I)
YEARS = re.compile(r"(\d{1,2})\s*\+?\s*(?:(?:-|–|to)\s*\d{1,2}\s*\+?\s*)?years?[^.]{0,80}?experience", re.I)
US_PLACE = re.compile(
    r"(United States|\bUSA?\b|U\.S\.|New York|NYC|San Francisco|\bSF\b|Seattle|Austin|Boston|Chicago"
    r"|Alabama|Alaska|Arizona|Arkansas|California|Colorado|Connecticut|Delaware|Florida|Hawaii|Idaho|Illinois"
    r"|Indiana|Iowa|Kansas|Kentucky|Louisiana|Maine|Maryland|Massachusetts|Michigan|Minnesota|Mississippi"
    r"|Missouri|Montana|Nebraska|Nevada|New Hampshire|New Jersey|New Mexico|North Carolina|North Dakota|Ohio"
    r"|Oklahoma|Oregon|Pennsylvania|Rhode Island|South Carolina|South Dakota|Tennessee|Texas|Utah|Vermont"
    r"|Virginia|Washington|Wisconsin|Wyoming"
    r"|, (A[LKZR]|C[AOT]|D[CE]|FL|GA|HI|I[DLNA]|K[SY]|LA|M[EDAINSOT]|N[EVHJMYCD]|O[HKR]|PA|RI|S[CD]|T[NX]|UT|V[TA]|W[AVIY])\b)")


def has_word(word, text):
    return re.search(rf"(?<!\w){re.escape(word)}(?!\w)", text) is not None


def role_type(title):
    """Which kind of role this is, or None if it isn't one I want."""
    title = title.lower()
    if any(has_word(word, title) for word in SKIP):
        return None
    for role, words in ROLES.items():
        if any(has_word(word, title) for word in words):
            return role
    return None


def make_row(role, company, title, location, experience, visa, posted, link):
    title = re.sub(r"^New Grad \d{4}:\s*", "", title)
    if any(has_word(name, company.lower()) for name in DEFENSE):
        visa = "Defense company - may need citizenship"
    return {"role": role, "company": company.strip(), "title": title.strip(), "location": location,
            "experience": experience, "visa": visa, "posted": posted, "link": link}


def from_job_list(url, cutoff):
    """Jobs from a public new-grad list."""
    response = requests.get(url, timeout=60)
    response.raise_for_status()
    rows = []
    for job in response.json():
        posted = datetime.fromtimestamp(job["date_posted"], timezone.utc)
        if posted < cutoff or not job.get("active") or not job.get("is_visible", True):
            continue
        role = role_type(job["title"])
        us_places = [place for place in job.get("locations", []) if US_PLACE.search(place)]
        visa = job.get("sponsorship", "Other")
        degrees = job.get("degrees") or ["Master's"]
        if not role or not us_places or not {"Bachelor's", "Master's"} & set(degrees):
            continue
        if visa in ("Does Not Offer Sponsorship", "U.S. Citizenship is Required"):
            continue
        visa = "Offers sponsorship" if visa == "Offers Sponsorship" else "Not stated - check"
        rows.append(make_row(role, job["company_name"], job["title"], "; ".join(us_places[:3]),
                             "New-grad list", visa, posted, job["url"]))
    return rows


def from_company(company, cutoff):
    """Jobs straight from one company's Greenhouse board, checking the full description."""
    url = f"https://boards-api.greenhouse.io/v1/boards/{company}/jobs"
    response = requests.get(url, params={"content": "true"}, timeout=60)
    response.raise_for_status()
    rows = []
    for job in response.json()["jobs"]:
        role = role_type(job["title"])
        place = job["location"]["name"]
        if not role or not job.get("first_published") or not US_PLACE.search(place):
            continue
        posted = datetime.fromisoformat(job["first_published"])
        text = html.unescape(re.sub(r"<[^>]+>", " ", html.unescape(job.get("content") or "")))
        years = max((int(number) for number in YEARS.findall(text)), default=None)
        if posted < cutoff or NO_VISA.search(text) or (years is not None and years > MAX_YEARS):
            continue
        visa = "Sponsorship mentioned" if YES_VISA.search(text) else "Not stated - check"
        experience = "Not stated - check" if years is None else f"{years} years"
        rows.append(make_row(role, company.title(), job["title"], place, experience, visa,
                             posted, job["absolute_url"]))
    return rows


def explain(error):
    """Short reason for a failure. Never prints the URL."""
    status = getattr(error.response, "status_code", None)
    return f"HTTP {status}" if status else type(error).__name__


def newest(rows, limit):
    return sorted(remove_repeats(rows), key=lambda row: row["posted"], reverse=True)[:limit]


def remove_repeats(rows):
    unique = {}
    for row in rows:
        unique.setdefault((row["company"].lower(), row["title"].lower()), row)
    return list(unique.values())


def save_excel(rows, new_since, path):
    book = Workbook()
    sheet = book.active
    sheet.title = "Jobs"
    sheet.append(["New?", "Role type", "Company", "Title", "Location", "Experience", "Visa", "Posted", "Apply link"])
    for row in rows:
        is_new = row["posted"] >= new_since
        posted = row["posted"].astimezone(MY_TIME).strftime("%b %d, %I:%M %p")
        sheet.append(["NEW" if is_new else "Earlier", row["role"], row["company"], row["title"], row["location"],
                      row["experience"], row["visa"], posted, row["link"]])
        if is_new:
            sheet.cell(sheet.max_row, 1).font = Font(bold=True, color="00803C")
        link = sheet.cell(sheet.max_row, 9)
        link.hyperlink = row["link"]
        link.font = Font(color="0563C1", underline="single")
    for cell in sheet[1]:
        cell.font = Font(bold=True)
    for column, width in zip("ABCDEFGHI", [10, 24, 26, 55, 36, 19, 38, 17, 70]):
        sheet.column_dimensions[column].width = width
    sheet.freeze_panes = "A2"
    sheet.auto_filter.ref = sheet.dimensions
    book.save(path)


def plain(text):
    """Make outside text safe to show in a Markdown table."""
    text = " ".join(text.split())
    return re.sub(r"([\\|\[\]<>*_`])", r"\\\1", text).replace("@", "(at)")


def save_message(rows, new_since, path):
    """The daily message: new jobs first, then earlier ones, each with an apply link."""
    lines = []
    for heading, is_new in (("New jobs", True), ("Earlier, from the last 5 days", False)):
        group = [row for row in rows if (row["posted"] >= new_since) == is_new]
        if not group:
            continue
        lines += [f"## {heading} ({len(group)})", "", "| Apply | Company | Title | Location | Visa |",
                  "| --- | --- | --- | --- | --- |"]
        for row in group:
            link = f"[Apply](<{row['link']}>)" if re.match(r"https?://[^\s<>|]+$", row["link"]) else "See Excel"
            lines.append(f"| {link} | {plain(row['company'])} | {plain(row['title'])} "
                         f"| {plain(row['location'])} | {plain(row['visa'])} |")
        lines.append("")
    Path(path).write_text("\n".join(lines) or "No matching jobs today.\n", encoding="utf-8")


def main():
    hours = int(sys.argv[1]) if len(sys.argv) > 1 else 24
    now = datetime.now(timezone.utc)
    new_since = now - timedelta(hours=hours)
    cutoff = now - timedelta(hours=max(hours, FILL_HOURS))
    rows, working = [], 0
    sources = [(url.split("/")[3] + " list", from_job_list, url) for url in JOB_LISTS]
    sources += [(company, from_company, company) for company in COMPANIES]
    for name, fetch, target in sources:
        try:
            found = fetch(target, cutoff)
        except requests.RequestException as error:
            print(f"[FAILED] {name}: {explain(error)}")
            continue
        print(f"{name}: {len(found)} fit")
        rows += found
        working += 1
    if not working:
        sys.exit("Every job source failed, so there is no list today.")
    jobs = newest(rows, MAX_JOBS)
    new_count = sum(row["posted"] >= new_since for row in jobs)
    save_excel(jobs, new_since, "jobs.xlsx")
    save_message(jobs, new_since, "jobs.md")
    print(f"\nSaved {len(jobs)} jobs to jobs.xlsx: {new_count} new in the last {hours} hours, "
          f"{len(jobs) - new_count} earlier")


if __name__ == "__main__":
    main()
