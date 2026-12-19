"""Collect every free-licensed image used on the Wikipedia pages about Army badges, plus a few
direct Commons titles, and make labelled contact sheets. Runs on GitHub Actions."""
import json, os, re, time, urllib.parse, urllib.request
from PIL import Image, ImageDraw
UA = "MilitaryInfo-image-finder/1.0 (https://github.com/Blackout-78/MilitaryInfo)"
OK = re.compile(r"public domain|^pd[- ]|cc0", re.I)
PAGES = ["Marksmanship badges (United States)", "Badges of the United States Army", "Physical Fitness Badge",
         "United States Army Recruiting Command", "Identification badges of the United States Army",
         "Army Career Counselor", "United States Army Retired", "Retired Service Identification Badge",
         "Excellence-in-Competition badge", "Distinguished Marksman Badge", "Combat Infantryman Badge",
         "Badges of the United States Army (Army Physical Fitness)", "United States Army Marksmanship Unit"]
DIRECT = ["File:US Army Excellence-in-Competition Pistol Badge.png", "File:US Army Excellence-in-Competition Rifle Badge.png",
          "File:US Army EIC Badges.png", "File:Distinguished Marksmanship Badges.png", "File:Markesman Weapons Qual Badge.png",
          "File:US Army Marksmanship Badges.png", "File:US Army Interservice Competition Badge.png",
          "File:US Army Physical Fitness Badge.png", "File:US Army Career Counselor Badge.png",
          "File:US Army Retired Service Identification Badge.png"]
def get(url):
    for _ in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=40) as r: return r.read()
        except Exception: time.sleep(2)
    return b""
def api(host, **p):
    p["format"] = "json"; b = get(f"https://{host}/w/api.php?" + urllib.parse.urlencode(p))
    try: return json.loads(b)
    except Exception: return {}
titles = list(DIRECT)
for pg in PAGES:
    d = api("en.wikipedia.org", action="parse", page=pg, prop="images", redirects=1)
    for im in d.get("parse", {}).get("images", []):
        if re.search(r"\.(png|jpe?g|svg)$", im, re.I): titles.append("File:" + im.replace("_", " "))
    print(pg, len(d.get("parse", {}).get("images", [])))
    time.sleep(0.4)
titles = list(dict.fromkeys(titles)); print(len(titles), "titles")
cands = []
for i in range(0, len(titles), 40):
    d = api("commons.wikimedia.org", action="query", titles="|".join(titles[i:i+40]), prop="imageinfo",
            iiprop="url|size|mime|extmetadata", iiurlwidth=300)
    for p in (d.get("query", {}).get("pages", {}) or {}).values():
        ii = (p.get("imageinfo") or [None])[0]
        if not ii: continue
        lic = (ii.get("extmetadata", {}).get("LicenseShortName", {}) or {}).get("value", "")
        if not OK.search(lic) or ii["width"] < 120: continue
        cands.append({"title": p["title"], "license": lic, "w": ii["width"], "h": ii["height"], "thumb": ii.get("thumburl") or ii["url"], "page": ii["descriptionurl"]})
    time.sleep(0.4)
os.makedirs("cands3", exist_ok=True); keep = []
for c in cands:
    b = get(c["thumb"])
    if not b: continue
    n = len(keep); open(f"cands3/{n:03d}.img", "wb").write(b); keep.append(c)
json.dump(keep, open("cands3/candidates.json", "w"), indent=1)
for n, c in enumerate(keep): print(n, c["license"][:10], c["w"], c["h"], c["title"][:90])
PER = 12
for k in range(0, len(keep), PER):
    im = Image.new("RGB", (1500, 3 * 300), "#222"); d = ImageDraw.Draw(im)
    for j, c in enumerate(keep[k:k+PER]):
        x, y = (j % 6) * 250 + 5, (j // 6) * 450 + 5
        try:
            t = Image.open(f"cands3/{k+j:03d}.img").convert("RGBA"); bg = Image.new("RGBA", t.size, "#ffffff"); bg.alpha_composite(t)
            t = bg.convert("RGB"); t.thumbnail((240, 360)); im.paste(t, (x, y))
        except Exception: pass
        d.text((x, y + 365), f"#{k+j} {c['title'][5:38]}", fill="yellow")
        d.text((x, y + 378), f"{c['title'][38:70]}", fill="white")
    im = im.crop((0, 0, 1500, 900)); im.save(f"cands3/sheet_{k//PER:02d}.png")
