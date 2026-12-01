#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
生成手机端「资料」页所需的静态资源与清单。

用法：
    python tools/build_materials.py --src <资料根目录> --out <输出目录>

产物结构：
    <out>/manifest.json
    <out>/files/<原相对路径>            pdf/png/xlsx 原样复制
    <out>/files/<原相对路径>.html        md 转成带样式的 HTML（手机浏览器直接看）

清单按「科目 → 分组（章节/类目）→ 文件」组织，前端只读 manifest.json。
"""

import argparse
import html
import json
import os
import re
import shutil
import sys
import time

# 目录名 → 科目代号；顺序即前端展示顺序
SUBJECT_DIRS = [
    ("数据结构", "DS", "数据结构"),
    ("计算机组成原理", "CO", "计算机组成原理"),
    ("操作系统", "OS", "操作系统"),
    ("计算机网络", "CN", "计算机网络"),
    ("数学", "MATH", "数学一"),
    ("数学一", "MATH", "数学一"),
    ("政治", "POLITICS", "政治"),
]

# 非科目维度的公共资料，单独归到 OUTLINE 类目
OUTLINE_CODE = "OUTLINE"
OUTLINE_NAME = "大纲与综合"

KEEP_EXT = {".pdf", ".png", ".jpg", ".jpeg", ".xlsx"}
SKIP_DIR_PREFIX = ("05-",)  # 内部调研报告，不上手机


# ----------------------------------------------------------------------
# 工具函数
# ----------------------------------------------------------------------

def natural_key(name):
    """第2章 排在 第10章 前面；1.2 排在 1.10 前面"""
    return [int(p) if p.isdigit() else p for p in re.split(r"(\d+)", name)]


def chapter_no(name):
    m = re.search(r"第\s*(\d+)\s*章", name)
    return int(m.group(1)) if m else 999


# ----------------------------------------------------------------------
# 极简 Markdown → HTML（不依赖第三方库）
# ----------------------------------------------------------------------

def inline(text):
    """行内元素：转义后处理加粗、行内代码、链接"""
    text = html.escape(text, quote=False)
    text = re.sub(r"`([^`]+)`", r"<code>\1</code>", text)
    text = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"(?<!\*)\*([^*\n]+)\*(?!\*)", r"<em>\1</em>", text)
    text = re.sub(r"\[([^\]]+)\]\((https?://[^)]+)\)", r'<a href="\2" target="_blank" rel="noreferrer">\1</a>', text)
    return text


def md_to_html_body(md):
    lines = md.replace("\r\n", "\n").split("\n")
    out = []
    i = 0
    n = len(lines)
    para = []          # 段落缓冲
    list_type = None   # 'ul' / 'ol'
    in_code = False
    code_buf = []

    def flush_para():
        nonlocal para
        if para:
            out.append("<p>" + "<br>".join(inline(x) for x in para) + "</p>")
            para = []

    def close_list():
        nonlocal list_type
        if list_type:
            out.append("</%s>" % list_type)
            list_type = None

    while i < n:
        raw = lines[i]
        line = raw.rstrip()
        stripped = line.strip()

        # 代码块
        if stripped.startswith("```"):
            if in_code:
                out.append("<pre><code>" + html.escape("\n".join(code_buf)) + "</code></pre>")
                code_buf = []
                in_code = False
            else:
                flush_para()
                close_list()
                in_code = True
            i += 1
            continue
        if in_code:
            code_buf.append(raw)
            i += 1
            continue

        if not stripped:
            flush_para()
            close_list()
            i += 1
            continue

        # 分隔线
        if re.fullmatch(r"(-{3,}|\*{3,}|_{3,})", stripped):
            flush_para()
            close_list()
            out.append("<hr>")
            i += 1
            continue

        # 标题：把紧随其后的非空行合并进来（有些 md 标题被硬换行截断）
        m = re.match(r"^(#{1,6})\s+(.*)$", stripped)
        if m:
            flush_para()
            close_list()
            level = len(m.group(1))
            title = m.group(2).strip()
            while i + 1 < n:
                nxt = lines[i + 1].strip()
                if not nxt or nxt.startswith("#") or re.match(r"^([-*+]|\d+\.)\s", nxt):
                    break
                title += nxt
                i += 1
            out.append("<h%d>%s</h%d>" % (level, inline(title), level))
            i += 1
            continue

        # 引用
        m = re.match(r"^>\s?(.*)$", stripped)
        if m:
            flush_para()
            close_list()
            quote = [m.group(1)]
            while i + 1 < n and lines[i + 1].strip().startswith(">"):
                i += 1
                quote.append(re.sub(r"^>\s?", "", lines[i].strip()))
            out.append("<blockquote>" + "<br>".join(inline(x) for x in quote) + "</blockquote>")
            i += 1
            continue

        # 表格：| a | b | 紧跟 |---|---|
        if stripped.startswith("|") and i + 1 < n and re.match(r"^\|[\s:|-]+\|?\s*$", lines[i + 1].strip()):
            flush_para()
            close_list()

            def cells(row):
                row = row.strip()
                if row.startswith("|"):
                    row = row[1:]
                if row.endswith("|"):
                    row = row[:-1]
                return [c.strip() for c in row.split("|")]

            header = cells(stripped)
            i += 2
            rows = []
            while i < n and lines[i].strip().startswith("|"):
                rows.append(cells(lines[i].strip()))
                i += 1
            buf = ["<table><thead><tr>"]
            buf += ["<th>" + inline(c) + "</th>" for c in header]
            buf.append("</tr></thead><tbody>")
            for r in rows:
                buf.append("<tr>" + "".join("<td>" + inline(c) + "</td>" for c in r) + "</tr>")
            buf.append("</tbody></table>")
            out.append("".join(buf))
            continue

        # 无序列表
        m = re.match(r"^[-*+]\s+(.*)$", stripped)
        if m:
            flush_para()
            if list_type != "ul":
                close_list()
                out.append("<ul>")
                list_type = "ul"
            out.append("<li>" + inline(m.group(1)) + "</li>")
            i += 1
            continue

        # 有序列表
        m = re.match(r"^(\d+)[.)]\s+(.*)$", stripped)
        if m:
            flush_para()
            if list_type != "ol":
                close_list()
                out.append("<ol>")
                list_type = "ol"
            out.append("<li>" + inline(m.group(2)) + "</li>")
            i += 1
            continue

        # 普通段落：连续非空行合并
        para.append(stripped)
        i += 1

    flush_para()
    close_list()
    if in_code and code_buf:
        out.append("<pre><code>" + html.escape("\n".join(code_buf)) + "</code></pre>")
    return "\n".join(out)


HTML_TPL = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{title}</title>
<style>
  :root {{ color-scheme: light; }}
  body {{
    margin: 0; padding: 18px 16px 60px;
    font: 16px/1.75 -apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif;
    color: #323233; background: #fff;
    max-width: 720px; margin-left: auto; margin-right: auto;
    -webkit-text-size-adjust: 100%;
  }}
  h1 {{ font-size: 21px; line-height: 1.4; margin: 8px 0 18px; }}
  h2 {{ font-size: 18px; margin: 26px 0 10px; padding-left: 9px; border-left: 4px solid #07c160; }}
  h3 {{ font-size: 16px; margin: 20px 0 8px; color: #07c160; }}
  h4, h5, h6 {{ font-size: 15px; margin: 16px 0 6px; }}
  p {{ margin: 10px 0; }}
  ul, ol {{ padding-left: 22px; margin: 10px 0; }}
  li {{ margin: 6px 0; }}
  blockquote {{
    margin: 14px 0; padding: 10px 12px; background: #f7f8fa;
    border-left: 3px solid #c8c9cc; color: #646566; font-size: 14px; border-radius: 0 6px 6px 0;
  }}
  code {{ background: #f2f3f5; padding: 2px 5px; border-radius: 4px; font-size: 13px; }}
  pre {{ background: #f7f8fa; padding: 12px; border-radius: 8px; overflow-x: auto; }}
  pre code {{ background: none; padding: 0; }}
  a {{ color: #1989fa; word-break: break-all; }}
  hr {{ border: none; border-top: 1px solid #ebedf0; margin: 22px 0; }}
  table {{ border-collapse: collapse; width: 100%; font-size: 14px; margin: 12px 0; }}
  th, td {{ border: 1px solid #ebedf0; padding: 7px 9px; text-align: left; }}
  th {{ background: #f7f8fa; }}
</style>
</head>
<body>
{body}
</body>
</html>
"""


def convert_md(src_path, dst_path):
    with open(src_path, "r", encoding="utf-8", errors="replace") as f:
        md = f.read()
    title = os.path.splitext(os.path.basename(src_path))[0]
    body = md_to_html_body(md)
    with open(dst_path, "w", encoding="utf-8") as f:
        f.write(HTML_TPL.format(title=html.escape(title), body=body))


# ----------------------------------------------------------------------
# 收集
# ----------------------------------------------------------------------

def collect(src_root, out_root):
    files_root = os.path.join(out_root, "files")
    subjects = {}   # code -> {name, groups: {gname: [files]}}

    def ensure_subject(code, name):
        if code not in subjects:
            subjects[code] = {"code": code, "name": name, "groups": {}}
        return subjects[code]

    def add_file(code, subj_name, group, path, display_name=None, order_key=None):
        subj = ensure_subject(code, subj_name)
        rel = os.path.relpath(path, src_root).replace("\\", "/")
        ext = os.path.splitext(path)[1].lower()
        if ext not in KEEP_EXT and ext != ".md":
            return
        dst_rel = rel
        if ext == ".md":
            dst_rel = rel[:-3] + ".html"
        dst = os.path.join(files_root, dst_rel.replace("/", os.sep))
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        if ext == ".md":
            convert_md(path, dst)
            ftype = "doc"
        else:
            shutil.copy2(path, dst)
            ftype = ext.lstrip(".")

        name = display_name or os.path.splitext(os.path.basename(path))[0]
        entry = {
            "name": name,
            "path": "files/" + dst_rel,
            "type": ftype,
            "size": os.path.getsize(dst),
            "order": order_key if order_key is not None else natural_key(name),
        }
        subj["groups"].setdefault(group, []).append(entry)

    for dirpath, dirnames, filenames in os.walk(src_root):
        dirnames[:] = sorted(
            [d for d in dirnames if not d.startswith(SKIP_DIR_PREFIX) and not d.startswith(".")],
            key=natural_key,
        )
        rel_dir = os.path.relpath(dirpath, src_root).replace("\\", "/")
        if rel_dir == ".":
            rel_dir = ""
        parts = rel_dir.split("/") if rel_dir else []
        top = parts[0] if parts else ""

        code = subj_name = None
        group = None

        if top.startswith("00-"):
            code, subj_name, group = OUTLINE_CODE, OUTLINE_NAME, "考试大纲"
        elif top.startswith("01-"):
            if len(parts) >= 2:
                for dname, c, sname in SUBJECT_DIRS:
                    if parts[1] == dname:
                        code, subj_name = c, sname
                        break
            group = None  # 每章一组，下面按文件名判断
        elif top.startswith("02-"):
            code, subj_name = "CO", "计算机组成原理"
            group = "逐节笔记 · " + (parts[1] if len(parts) >= 2 else "补充")
        elif top.startswith("03-"):
            code, subj_name, group = OUTLINE_CODE, OUTLINE_NAME, "真题与考频"
        elif top.startswith("04-"):
            if len(parts) >= 2:
                for dname, c, sname in SUBJECT_DIRS:
                    if parts[1] == dname:
                        code, subj_name = c, sname
                        break
            group = "思维导图"
        elif rel_dir == "":
            code, subj_name, group = OUTLINE_CODE, OUTLINE_NAME, "资料索引"

        if code is None:
            continue

        for fn in sorted(filenames, key=natural_key):
            if fn.startswith("."):
                continue
            path = os.path.join(dirpath, fn)
            if top.startswith("01-"):
                cn = chapter_no(fn)
                gname = ("第%d章" % cn) if cn != 999 else "综合资料"
                # 用章名做分组标题更好读：第3章 栈，队列和数组
                m = re.match(r"^(第\d+章)\s*(.+)$", os.path.splitext(fn)[0])
                if m:
                    gname = m.group(1) + " " + m.group(2)
                add_file(code, subj_name, gname, path, order_key=[chapter_no(fn), natural_key(fn)])
            else:
                add_file(code, subj_name, group, path)

    return subjects


def sort_groups(groups):
    """章节组按章号在前，其余组按出现顺序靠后"""
    def gkey(item):
        name, _ = item
        cn = chapter_no(name)
        return (0 if cn != 999 else 1, cn, natural_key(name))

    ordered = sorted(groups.items(), key=gkey)
    result = []
    for name, files in ordered:
        files.sort(key=lambda f: f["order"])
        for f in files:
            f.pop("order", None)
        result.append({"name": name, "files": files})
    return result


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", required=True, help="资料根目录")
    ap.add_argument("--out", required=True, help="输出目录（会写入 manifest.json 与 files/）")
    args = ap.parse_args()

    src = os.path.abspath(args.src)
    out = os.path.abspath(args.out)
    if not os.path.isdir(src):
        sys.exit("资料目录不存在: " + src)

    files_root = os.path.join(out, "files")
    if os.path.isdir(files_root):
        shutil.rmtree(files_root)
    os.makedirs(files_root, exist_ok=True)

    subjects = collect(src, out)

    # 六科固定顺序，OUTLINE 放最后
    order = ["DS", "CO", "OS", "CN", "MATH", "POLITICS", OUTLINE_CODE]
    name_map = {c: n for c, n in [("DS", "数据结构"), ("CO", "计算机组成原理"), ("OS", "操作系统"),
                                  ("CN", "计算机网络"), ("MATH", "数学一"), ("POLITICS", "政治"),
                                  (OUTLINE_CODE, OUTLINE_NAME)]}
    manifest_subjects = []
    total = 0
    for code in order:
        s = subjects.get(code)
        if not s:
            manifest_subjects.append({"code": code, "name": name_map[code], "groups": []})
            continue
        groups = sort_groups(s["groups"])
        cnt = sum(len(g["files"]) for g in groups)
        total += cnt
        manifest_subjects.append({"code": code, "name": name_map[code], "groups": groups})

    manifest = {
        "generated": time.strftime("%Y-%m-%d %H:%M"),
        "total": total,
        "subjects": manifest_subjects,
    }
    with open(os.path.join(out, "manifest.json"), "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=1)

    size = 0
    for dirpath, _, filenames in os.walk(files_root):
        for fn in filenames:
            size += os.path.getsize(os.path.join(dirpath, fn))

    print("科目数: %d  文件数: %d  体积: %.1f MB" % (len(manifest_subjects), total, size / 1024 / 1024))
    for s in manifest_subjects:
        n = sum(len(g["files"]) for g in s["groups"])
        print("  %-8s %-10s 分组 %2d  文件 %3d" % (s["code"], s["name"], len(s["groups"]), n))


if __name__ == "__main__":
    main()
