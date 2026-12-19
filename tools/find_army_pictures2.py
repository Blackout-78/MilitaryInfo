"""Find free-licensed Commons images for the 20 Army badges that still have no picture. Runs on GitHub Actions. Writes
cands2/<id>_<n>.jpg thumbnails, cands2/candidates.json, and contact sheets cands2/sheet_<k>.png."""
import json, os, re, sys, time, urllib.parse, urllib.request
from PIL import Image, ImageDraw
API = "https://commons.wikimedia.org/w/api.php"
UA = "MilitaryInfo-image-finder/1.0 (https://github.com/Blackout-78/MilitaryInfo)"
OK = re.compile(r"public domain|^pd[- ]|cc0", re.I)
Q = {
 "b-army-physical-fitness-badge": ["APFT badge", "Physical Fitness Badge US Army 270 points"],
 "b-airborne-tab": ["Airborne tab US Army blue", "Airborne Tab United States Army"],
 "b-u-s-army-recruiter-identification-badge": ["Army Recruiter Identification Badge gold", "Recruiter badge United States Army", "Army Recruiting badge"],
 "b-army-career-counselor-identification-badge": ["Career Counselor Identification Badge Army", "Army Career Counselor badge"],
 "b-retired-service-identification-badge": ["Retired Service Identification Badge United States Army", "Army retired badge"],
 "b-marksman-qualification-badge": ["Marksman Badge US Army", "Army Marksmanship Qualification Badges", "Weapons qualification badges Army"],
 "b-distinguished-international-shooter-badge": ["Distinguished International Shooter", "Distinguished Marksmanship Badges"],
 "b-national-trophy-match-badge": ["National Match badge Army", "National Trophy Individual Match badge"],
 "b-interservice-competition-badge": ["Inter-Service Rifle badge", "Interservice Championship Badge"],
 "b-excellence-in-competition-rifleman-badge": ["Army Excellence in Competition badge", "EIC badge bronze silver gold rifle Army"],
}
def get(params):
    url = API + "?" + urllib.parse.urlencode(params)
    for _ in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=40) as r: return json.load(r)
        except Exception as e: time.sleep(2)
    return {}
def search(term):
    d = get({"action":"query","format":"json","generator":"search","gsrnamespace":6,"gsrsearch":term,"gsrlimit":10,
             "prop":"imageinfo","iiprop":"url|size|mime|extmetadata","iiurlwidth":360})
    r = []
    for p in (d.get("query",{}).get("pages",{}) or {}).values():
        ii = (p.get("imageinfo") or [{}])[0]; m = ii.get("extmetadata",{})
        lic = (m.get("LicenseShortName",{}) or {}).get("value","")
        if not OK.search(lic) or ii.get("mime") not in ("image/png","image/jpeg","image/svg+xml"): continue
        r.append({"title":p["title"],"license":lic,"w":ii.get("width"),"h":ii.get("height"),"thumb":ii.get("thumburl"),
                  "page":ii.get("descriptionurl"),"url":ii.get("url"),"mime":ii.get("mime")})
    return r
os.makedirs("cands2", exist_ok=True); out = {}; sheets = []
for eid, qs in Q.items():
    seen = {}; 
    for q in qs:
        for c in search(q):
            if c["title"] not in seen and not re.search(r"\.pdf|ribbon|ceremony|awarded|presents|receives", c["title"], re.I): seen[c["title"]] = c
        time.sleep(0.5)
    cs = list(seen.values())[:6]; out[eid] = cs
    for i, c in enumerate(cs):
        try:
            req = urllib.request.Request(c["thumb"], headers={"User-Agent": UA})
            open(f"cands2/{eid}_{i}.img", "wb").write(urllib.request.urlopen(req, timeout=40).read()); time.sleep(0.3)
        except Exception as e: c["err"] = str(e)
    print(f"== {eid}: {len(cs)}"); [print("  ", c["license"], c["w"], "x", c["h"], c["title"][:80]) for c in cs]
json.dump(out, open("cands2/candidates.json","w"), indent=1)
# contact sheets: 3 entries per sheet, up to 6 thumbs each
ids = list(out); 
for k in range(0, len(ids), 3):
    im = Image.new("RGB", (1500, 3*300), "#222"); d = ImageDraw.Draw(im)
    for r, eid in enumerate(ids[k:k+3]):
        d.text((6, r*300+4), eid, fill="yellow")
        for i, c in enumerate(out[eid]):
            try:
                t = Image.open(f"cands2/{eid}_{i}.img").convert("RGBA"); bg = Image.new("RGBA", t.size, "#ffffff"); bg.alpha_composite(t)
                t = bg.convert("RGB"); t.thumbnail((240, 240)); im.paste(t, (i*250+5, r*300+20))
                d.text((i*250+5, r*300+264), f"{i} {c['license'][:14]} {c['w']}x{c['h']}", fill="white")
            except Exception: pass
    im.save(f"cands2/sheet_{k//3:02d}.png")
