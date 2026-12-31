// PROTOTYPE. Run: node serve.mjs [private address]   Then open http://localhost:4180
import {createServer} from "node:http";
import {existsSync, readFileSync as r, statSync} from "node:fs";
const d = import.meta.dirname + "/", b = n => r(d + n).toString("base64");
// Real app names and icons stay outside Git: PROTO_APPS points to a private JSON file.
const apps = () => { const f = process.env.PROTO_APPS; return f && existsSync(f) ? r(f, "utf8") : "[]"; };
const name = () => { const f = process.env.PROTO_NAME; return f && existsSync(f) ? r(f, "utf8") : '"Sam & Robin"'; };
const page = () => {
  const a = r(d + "stills.txt", "utf8").trim().split("\n");
  a.push(a[1]); a[1] = "";
  return r(d + "proto.src.html", "utf8").replace("@@ATK@@", () => b("AtkinsonHyperlegibleNext-latin.woff2"))
    .replace("@@APPS@@", apps).replace("@@NAME@@", name).replace("@@STILLS@@", () => JSON.stringify(a));
};
const app = (q, s) => {
  if (q.url === "/v") return s.end(String(statSync(d + "proto.src.html").mtimeMs));
  if (q.url !== "/") { s.statusCode = 404; return s.end(); }
  s.setHeader("content-type", "text/html; charset=utf-8"); s.setHeader("cache-control", "no-store"); s.end(page());
};
for (const h of ["127.0.0.1", ...process.argv.slice(2)]) createServer(app).listen(+process.env.PORT || 4180, h, () => console.log(`http://${h}:${process.env.PORT || 4180}`));
