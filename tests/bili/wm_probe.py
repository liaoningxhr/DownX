# -*- coding: utf-8 -*-
"""B 站水印溯源台：同一视频，逐个 playurl 变体看返回的是 durl（单文件，html5 带水印）
还是 dash（音视频分离，无水印），以及各自画质。
用法: python tests/bili/wm_probe.py [BV号]
"""
import json
import sys
import urllib.request
import uuid

BV = sys.argv[1] if len(sys.argv) > 1 else "BV1GJ411x7h7"
BUVID = uuid.uuid4().hex.upper() + "infoc"
UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")


def get(url, referer="https://www.bilibili.com/"):
    req = urllib.request.Request(url)
    req.add_header("User-Agent", UA)
    req.add_header("Referer", referer)
    req.add_header("Accept", "*/*")
    req.add_header("Cookie", "buvid3=" + BUVID)
    with urllib.request.urlopen(req, timeout=20) as r:
        return r.read().decode("utf-8", "replace")


def cid_of(bv):
    d = json.loads(get("https://api.bilibili.com/x/web-interface/view?bvid=" + bv))
    if d.get("code") != 0:
        raise SystemExit("view 失败: %s" % d.get("message"))
    v = d["data"]
    pages = v.get("pages") or []
    return (pages[0]["cid"] if pages else v.get("cid")), v.get("title", "")


def probe(name, cid, params):
    url = "https://api.bilibili.com/x/player/playurl?bvid=%s&cid=%s&%s" % (BV, cid, params)
    try:
        d = json.loads(get(url))
    except Exception as e:
        print("%-28s 请求异常 %s" % (name, e))
        return
    if d.get("code") != 0:
        print("%-28s code=%s msg=%s" % (name, d.get("code"), d.get("message")))
        return
    data = d.get("data") or {}
    q = data.get("quality")
    fmt = data.get("format", "")
    dash = data.get("dash")
    durl = data.get("durl")
    if dash:
        vids = dash.get("video") or []
        ids = []
        for v in vids:
            ids.append("%s/%sx%s" % (v.get("id"), v.get("width"), v.get("height")))
        u0 = (vids[0].get("baseUrl") or vids[0].get("base_url") or "") if vids else ""
        host = u0.split("/")[2] if "//" in u0 else ""
        print("%-28s DASH q=%s 档位=%s host=%s" % (name, q, ",".join(ids), host))
    elif durl:
        u0 = durl[0].get("url", "")
        host = u0.split("/")[2] if "//" in u0 else ""
        size = durl[0].get("size")
        print("%-28s DURL q=%s format=%s size=%s host=%s" % (name, q, fmt, size, host))
    else:
        print("%-28s 空返回 keys=%s" % (name, list(data.keys())))


def main():
    cid, title = cid_of(BV)
    print("视频:", BV, title[:30], "| cid:", cid)
    print("-" * 90)
    probe("当前未登录(html5 fnval=0)", cid, "qn=64&fnval=0&fourk=0&platform=html5&high_quality=1")
    probe("PC fnval=1 platform=pc", cid, "qn=80&fnval=1&fnver=0&fourk=1&platform=pc")
    probe("PC fnval=16 platform=pc", cid, "qn=80&fnval=16&fnver=0&fourk=1&platform=pc")
    probe("PC fnval=4048 platform=pc", cid, "qn=120&fnval=4048&fnver=0&fourk=1&platform=pc")
    probe("无 platform fnval=4048", cid, "qn=120&fnval=4048&fnver=0&fourk=1")
    probe("html5 fnval=4048", cid, "qn=120&fnval=4048&fnver=0&fourk=1&platform=html5")


if __name__ == "__main__":
    main()
