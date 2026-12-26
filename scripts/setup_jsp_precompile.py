#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Register every JSP as a startup-precompiled servlet in web.xml.

Tomcat compiles each <jsp-file> at application startup because of
<load-on-startup>. So after editing any JSP, a simple Tomcat restart is
enough -- no manual precompile step is needed.

Run this script only when JSP files are added or removed (not when their
content changes):
  python scripts/setup_jsp_precompile.py

Edits both the source web.xml and the deployed (target) web.xml, and
removes stale static JSP classes left over from the old JspC approach.
"""
import re
import shutil
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
ROOT = SCRIPT_DIR.parent
SRC_WEB = ROOT / "src" / "main" / "webapp" / "WEB-INF" / "web.xml"
APP = ROOT / "target" / "online-course-selection"
TARGET_WEB = APP / "WEB-INF" / "web.xml"

BEGIN = "<!-- JSP 启动预编译开始"
END = "<!-- JSP 启动预编译结束 -->"

JSP_DIR = ROOT / "src" / "main" / "webapp"


def servlet_name(jsp):
    # login.jsp -> jsp.login ; _topbar.jsp -> jsp._topbar
    return "jsp." + jsp[:-4]


def build_block(jsp_files):
    lines = []
    lines.append("    %s：容器启动时自动编译，改过 JSP 后重启即可生效 -->" % BEGIN)
    lines.append("")
    for jsp in jsp_files:
        name = servlet_name(jsp)
        lines.append("    <servlet>")
        lines.append("        <servlet-name>%s</servlet-name>" % name)
        lines.append("        <jsp-file>/%s</jsp-file>" % jsp)
        lines.append("        <load-on-startup>1</load-on-startup>")
        lines.append("    </servlet>")
        lines.append("")
    for jsp in jsp_files:
        name = servlet_name(jsp)
        lines.append("    <servlet-mapping>")
        lines.append("        <servlet-name>%s</servlet-name>" % name)
        lines.append("        <url-pattern>/%s</url-pattern>" % jsp)
        lines.append("    </servlet-mapping>")
        lines.append("")
    lines.append("    " + END)
    return "\n".join(lines) + "\n"


def apply(web, block):
    text = web.read_text(encoding="utf-8")
    # Replace any previous precompile block (old marker or new marker).
    pattern = re.compile(
        r"\s*<!--\s*(?:JSP 预编译映射开始|JSP 启动预编译开始).*?"
        r"<!--\s*JSP (?:预编译映射结束|启动预编译结束)\s*-->\s*",
        flags=re.S,
    )
    if pattern.search(text):
        text = pattern.sub("\n" + block + "\n", text, count=1)
    else:
        text = text.replace("</web-app>", block + "</web-app>")
    web.write_text(text, encoding="utf-8")
    return web


def main():
    jsp_files = sorted(
        p.name for p in JSP_DIR.glob("*.jsp") if p.is_file()
    )
    if not jsp_files:
        raise SystemExit("no JSP files found under %s" % JSP_DIR)

    block = build_block(jsp_files)
    changed = [apply(SRC_WEB, block)]
    if TARGET_WEB.exists() and TARGET_WEB.resolve() != SRC_WEB.resolve():
        changed.append(apply(TARGET_WEB, block))

    # Remove stale static classes from the old JspC approach so Tomcat
    # recompiles from source at startup instead of reusing them.
    stale = APP / "WEB-INF" / "classes" / "org" / "apache" / "jsp"
    removed = 0
    if stale.exists():
        for cls in stale.glob("*.class"):
            cls.unlink()
            removed += 1
        try:
            stale.rmdir()
        except OSError:
            pass

    print("registered %d JSPs for startup precompile" % len(jsp_files))
    print("updated: " + ", ".join(str(p) for p in changed))
    print("removed %d stale static JSP classes" % removed)
    print("restart Tomcat to activate")


if __name__ == "__main__":
    main()
