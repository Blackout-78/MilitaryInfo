"""Fetch the last Army badge pictures: Commons (public domain, with crops) and the official
Army Uniforms page on army.mil (U.S. Government work). Writes out4/badges/<id>.png, CREDITS rows
and probe.txt. Runs on GitHub Actions."""
import io, json, os, re, time, urllib.parse, urllib.request
from PIL import Image
UA = "MilitaryInfo-image-fetch/1.0 (https://github.com/Blackout-78/MilitaryInfo)"
OK = re.compile(r"public domain|^pd[- ]|cc0", re.I)
def get(url):
    err = None
    for _ in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=60) as r: return r.read()
        except Exception as e: err = e; time.sleep(2)
    raise err
COMMONS = {
 "b-excellence-in-competition-rifleman-badge": ("File:US Army EIC Badges.png", (0, 0.17, 0.5, 1.0)),
 "b-excellence-in-competition-pistol-shot-badge": ("File:US Army Excellence-in-Competition Pistol Badge.png", None),
 "b-army-physical-fitness-badge": ("File:United States Army Physical Fitness Badge.gif", None),
 "b-interservice-competition-badge": ("File:Army Interservice Competition Badge.jpg", None),
}
B = "https://www.army.mil/e2/images/rv7/uniforms/badges/service/"
ARMY = {
 "b-army-career-counselor-identification-badge": B + "Army_Career_Counselor_Identification_Badge_large.jpg",
 "b-retired-service-identification-badge": B + "Retired_Service_Identification_Badge_large.jpg",
 "b-marksman-qualification-badge": B + "Marksmanship_Badge_large.jpg",
 "b-sharpshooter-qualification-badge": B + "Sharpshooter_Marksmanship_Badge_large.jpg",
 "b-expert-qualification-badge": B + "Expert_Marksmenship_Badge_large.jpg",
}
PROBE = ["Physical_Fitness_Badge", "Army_Physical_Fitness_Badge", "Army_Physical_Fitness_Test_Badge", "National_Trophy_Match_Badge",
         "Excellence_in_Competition_Badge", "Interservice_Competition_Badge"]
os.makedirs("out4/badges", exist_ok=True); rows = []; log = []
def save(eid, im):
    im = im.convert("RGBA")
    if im.width > 600: im = im.resize((600, round(im.height * 600 / im.width)), Image.LANCZOS)
    im.save(f"out4/badges/{eid}.png"); log.append(f"ok {eid} {im.size}")
for eid, (title, crop) in COMMONS.items():
    try:
        q = urllib.parse.urlencode({"action": "query", "format": "json", "titles": title, "prop": "imageinfo", "iiprop": "url|size|extmetadata"})
        p = list(json.loads(get("https://commons.wikimedia.org/w/api.php?" + q))["query"]["pages"].values())[0]; ii = p["imageinfo"][0]
        lic = ii["extmetadata"].get("LicenseShortName", {}).get("value", "")
        if not OK.search(lic): log.append(f"SKIP license {eid} {lic}"); continue
        im = Image.open(io.BytesIO(get(ii["url"]))).convert("RGBA")
        if crop:
            w, h = im.size; im = im.crop((int(crop[0]*w), int(crop[1]*h), int(crop[2]*w), int(crop[3]*h)))
        save(eid, im)
        art = re.sub(r"<[^>]+>", "", ii["extmetadata"].get("Artist", {}).get("value", "")).strip()[:80]
        rows.append(f"| {eid} | {title[5:]}{' (cropped)' if crop else ''} | {lic} | {art or 'n/a'} | {ii['descriptionurl']} |")
    except Exception as e: log.append(f"FAIL {eid} {e}")
    time.sleep(0.5)
for eid, url in ARMY.items():
    try:
        save(eid, Image.open(io.BytesIO(get(url))))
        rows.append(f"| {eid} | {url.rsplit('/', 1)[1]} | U.S. Government work (U.S. Army) | U.S. Army | {url} |")
    except Exception as e: log.append(f"FAIL {eid} {e}")
for d in ("service", "combat"):
    for n in PROBE:
        for suf in ("_large.jpg", ".jpg"):
            u = f"https://www.army.mil/e2/images/rv7/uniforms/badges/{d}/{n}{suf}"
            try:
                b = get(u); log.append(f"PROBE HIT {u} {len(b)}"); open(f"out4/probe_{d}_{n}{suf}", "wb").write(b)
            except Exception: pass
open("out4/CREDITS.md", "w").write("\n".join(rows) + "\n"); open("out4/probe.txt", "w").write("\n".join(log) + "\n"); print("\n".join(log))
