"""Say on the run's page why a build failed.

GitHub shows a build's log only to people signed in to the repository, but
shows these notes to everyone. Each failed test becomes one note, and so does
Gradle's own "What went wrong", so a failure can be read without the log.
"""
import glob
import re
import sys
import xml.etree.ElementTree as ET


def note(title, text):
    # A note is one line: line breaks are written as %0A.
    text = text.strip()[:3000].replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::error title={title[:120]}::{text}")


failed = 0
for path in sorted(glob.glob("app/build/test-results/*/*.xml")):
    for case in ET.parse(path).getroot().iter("testcase"):
        for kind in ("failure", "error"):
            for problem in case.findall(kind):
                failed += 1
                if failed <= 8:
                    note(f"{case.get('classname', '').split('.')[-1]}: {case.get('name')}",
                         problem.get("message") or problem.text or "")

try:
    log = open(sys.argv[1], errors="replace").read()
except (IndexError, OSError):
    log = ""
wrong = re.search(r"\* What went wrong:\n(.*?)\n\* Try:", log, re.S)
if wrong:
    note("Gradle: what went wrong", wrong.group(1))
elif not failed:
    note("The build failed", "\n".join(log.splitlines()[-25:]) or "No test results and no build log were found.")
