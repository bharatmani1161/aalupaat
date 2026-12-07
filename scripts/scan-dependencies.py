"""Query OSV for Maven coordinates in a dedicated, populated Gradle module cache."""
import argparse
import json
from pathlib import Path
import urllib.request


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cache", type=Path, help="Gradle caches/modules-2/files-2.1")
    args = parser.parse_args()
    modules = sorted({(p.parts[-3] + ":" + p.parts[-2], p.parts[-1])
                      for p in args.cache.glob("*/*/*") if p.is_dir()})
    if not modules:
        raise SystemExit("No modules found")
    hits = []
    for start in range(0, len(modules), 100):
        batch = modules[start:start + 100]
        queries = [{"version": v, "package": {"ecosystem": "Maven", "name": n}} for n, v in batch]
        request = urllib.request.Request("https://api.osv.dev/v1/querybatch",
                                         data=json.dumps({"queries": queries}).encode(),
                                         headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(request, timeout=30) as reply:
            results = json.load(reply)["results"]
        if len(results) != len(batch):
            raise ValueError("Incomplete advisory response")
        for (name, version), result in zip(batch, results):
            for vuln in result.get("vulns", []):
                hits.append((name, version, vuln["id"]))
    print(f"{len(modules)} cached Maven coordinates checked; {len(hits)} advisory matches")
    for item in hits:
        print(*item)
    return bool(hits)


if __name__ == "__main__":
    raise SystemExit(main())
