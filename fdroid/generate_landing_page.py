#!/usr/bin/env python3
"""Generate the static GitHub Pages landing page and QR code for OpenLauncher."""

from __future__ import annotations

import argparse
import html
from pathlib import Path
from urllib.parse import urlparse

import segno


def format_fingerprint_blocks(fingerprint: str) -> str:
    """Group a SHA-256 hex fingerprint into 4-character uppercase blocks."""
    cleaned = fingerprint.strip().upper().replace(":", "").replace(" ", "")
    return " ".join(cleaned[i : i + 4] for i in range(0, len(cleaned), 4))


def build_fdroid_deeplink(repo_url: str, fingerprint: str) -> str:
    """Build an fdroidrepos:// deep link preserving host, path, and fingerprint."""
    parsed = urlparse(repo_url.rstrip("/"))
    clean_fp = fingerprint.strip().upper().replace(":", "").replace(" ", "")
    return f"fdroidrepos://{parsed.netloc}{parsed.path}?fingerprint={clean_fp}"


def render_html(
    *,
    repo_url: str,
    fdroid_link: str,
    fingerprint_raw: str,
    fingerprint_grouped: str,
    obtainium_url: str,
    latest_version: str,
) -> str:
    """Render the responsive dark-mode landing page HTML."""
    esc_repo_url = html.escape(repo_url, quote=True)
    esc_fdroid_link = html.escape(fdroid_link, quote=True)
    esc_fp_raw = html.escape(fingerprint_raw, quote=True)
    esc_fp_grouped = html.escape(fingerprint_grouped, quote=False)
    esc_obtainium_url = html.escape(obtainium_url, quote=True)
    esc_version = html.escape(latest_version, quote=False)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>OpenLauncher — F-Droid &amp; Obtainium</title>
  <link rel="icon" type="image/png" href="icon.png" />
  <style>
    :root {{
      --bg: #0b0b0c;
      --surface: #141417;
      --surface-elevated: #1c1c21;
      --border: #2a2a31;
      --text: #f4f4f6;
      --muted: #a1a1aa;
      --accent: #ffffff;
      --accent-ink: #0b0b0c;
      --secondary-bg: #232329;
      --secondary-hover: #2d2d35;
      --radius: 18px;
    }}
    * {{
      box-sizing: border-box;
    }}
    body {{
      margin: 0;
      min-height: 100vh;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
      background: radial-gradient(circle at top, #18181d 0%, var(--bg) 55%);
      color: var(--text);
      line-height: 1.5;
      padding: 32px 16px 48px;
      display: flex;
      justify-content: center;
    }}
    main {{
      width: 100%;
      max-width: 680px;
      display: flex;
      flex-direction: column;
      gap: 20px;
    }}
    .hero {{
      display: flex;
      align-items: center;
      gap: 18px;
      padding: 8px 4px;
    }}
    .hero img {{
      width: 72px;
      height: 72px;
      border-radius: 18px;
      border: 1px solid var(--border);
      flex-shrink: 0;
      background: #111;
    }}
    .hero-meta {{
      display: flex;
      flex-direction: column;
      gap: 4px;
    }}
    .title-row {{
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 10px;
    }}
    h1 {{
      margin: 0;
      font-size: 1.75rem;
      font-weight: 700;
      letter-spacing: -0.02em;
    }}
    .version-pill {{
      font-size: 0.8rem;
      font-weight: 600;
      padding: 3px 10px;
      border-radius: 999px;
      background: var(--surface-elevated);
      border: 1px solid var(--border);
      color: var(--text);
    }}
    .subtitle {{
      margin: 0;
      color: var(--muted);
      font-size: 0.96rem;
    }}
    .card {{
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: var(--radius);
      padding: 24px;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }}
    .card h2 {{
      margin: 0;
      font-size: 1.15rem;
      font-weight: 650;
      letter-spacing: -0.01em;
    }}
    .card p {{
      margin: 0;
      color: var(--muted);
      font-size: 0.94rem;
    }}
    .cta {{
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 12px 18px;
      border-radius: 12px;
      font-weight: 600;
      font-size: 0.96rem;
      text-decoration: none;
      background: var(--accent);
      color: var(--accent-ink);
      transition: opacity 0.15s ease;
      align-self: flex-start;
    }}
    .cta:hover {{
      opacity: 0.9;
    }}
    .qr-wrap {{
      align-self: center;
      background: #ffffff;
      padding: 14px;
      border-radius: 16px;
      line-height: 0;
      border: 1px solid var(--border);
    }}
    .qr-wrap img {{
      width: 200px;
      height: 200px;
      display: block;
    }}
    .field {{
      display: flex;
      flex-direction: column;
      gap: 6px;
    }}
    .field-label {{
      font-size: 0.78rem;
      text-transform: uppercase;
      letter-spacing: 0.06em;
      color: var(--muted);
      font-weight: 600;
    }}
    .copy-row {{
      display: flex;
      align-items: stretch;
      gap: 8px;
      background: var(--surface-elevated);
      border: 1px solid var(--border);
      border-radius: 12px;
      padding: 10px 12px;
    }}
    .copy-row code {{
      flex: 1;
      font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
      font-size: 0.84rem;
      color: var(--text);
      word-break: break-all;
      align-self: center;
    }}
    .copy-btn {{
      background: var(--secondary-bg);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 8px;
      padding: 6px 12px;
      font-size: 0.82rem;
      font-weight: 600;
      cursor: pointer;
      flex-shrink: 0;
    }}
    .copy-btn:hover {{
      background: var(--secondary-hover);
    }}
    footer {{
      display: flex;
      flex-wrap: wrap;
      gap: 16px;
      justify-content: center;
      padding-top: 8px;
      font-size: 0.88rem;
      color: var(--muted);
    }}
    footer a {{
      color: var(--text);
      text-decoration: none;
      border-bottom: 1px solid var(--border);
    }}
    footer a:hover {{
      border-bottom-color: var(--text);
    }}
  </style>
</head>
<body>
  <main>
    <header class="hero">
      <img src="icon.png" alt="OpenLauncher icon" />
      <div class="hero-meta">
        <div class="title-row">
          <h1>OpenLauncher</h1>
          <span class="version-pill">{esc_version}</span>
        </div>
        <p class="subtitle">Minimalist, fast Niagara-inspired Android launcher built with Kotlin &amp; Jetpack Compose.</p>
      </div>
    </header>

    <section class="card">
      <h2>F-Droid Repository (F-Droid / Droid-ify / Neo Store)</h2>
      <p>Add the official OpenLauncher F-Droid repository on your phone to install and receive signed automatic updates.</p>
      <a class="cta" href="{esc_fdroid_link}">Add to F-Droid</a>
      <div class="qr-wrap">
        <img src="qr.svg" alt="QR code to add the OpenLauncher F-Droid repository" />
      </div>
      <div class="field">
        <span class="field-label">Repository URL</span>
        <div class="copy-row">
          <code>{esc_repo_url}</code>
          <button type="button" class="copy-btn" data-copy="{esc_repo_url}">Copy</button>
        </div>
      </div>
      <div class="field">
        <span class="field-label">SHA-256 Fingerprint</span>
        <div class="copy-row">
          <code>{esc_fp_grouped}</code>
          <button type="button" class="copy-btn" data-copy="{esc_fp_raw}">Copy</button>
        </div>
      </div>
    </section>

    <section class="card">
      <h2>Obtainium</h2>
      <p>Track and update OpenLauncher straight from GitHub Releases inside Obtainium.</p>
      <a class="cta" href="{esc_obtainium_url}">Get it on Obtainium</a>
    </section>

    <footer>
      <a href="https://github.com/bonfiglioalessio/openLauncher/releases">GitHub Releases</a>
      <a href="https://github.com/bonfiglioalessio/openLauncher">Source Code</a>
      <a href="privacy-policy.html">Privacy Policy</a>
      <a href="https://github.com/bonfiglioalessio/openLauncher/blob/main/LICENSE">GPL-3.0 License</a>
    </footer>
  </main>

  <script>
    document.querySelectorAll('.copy-btn').forEach(function (button) {{
      button.addEventListener('click', function () {{
        var value = button.getAttribute('data-copy') || '';
        if (!navigator.clipboard) return;
        navigator.clipboard.writeText(value).then(function () {{
          var prev = button.textContent;
          button.textContent = 'Copied';
          setTimeout(function () {{
            button.textContent = prev;
          }}, 1500);
        }});
      }});
    }});
  </script>
</body>
</html>
"""


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo-url", required=True)
    parser.add_argument("--fingerprint", required=True)
    parser.add_argument("--obtainium-url", required=True)
    parser.add_argument("--latest-version", required=True)
    parser.add_argument("--output-dir", required=True)
    args = parser.parse_args()

    output_dir = Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)

    clean_fp = args.fingerprint.strip().upper().replace(":", "").replace(" ", "")
    repo_url = args.repo_url.rstrip("/")
    fdroid_link = build_fdroid_deeplink(repo_url, clean_fp)

    qr = segno.make(fdroid_link)
    qr.save(
        str(output_dir / "qr.svg"),
        dark="#111111",
        light="#ffffff",
        border=2,
        scale=6,
        xmldecl=False,
    )

    page_html = render_html(
        repo_url=repo_url,
        fdroid_link=fdroid_link,
        fingerprint_raw=clean_fp,
        fingerprint_grouped=format_fingerprint_blocks(clean_fp),
        obtainium_url=args.obtainium_url,
        latest_version=args.latest_version,
    )
    (output_dir / "index.html").write_text(page_html, encoding="utf-8")


if __name__ == "__main__":
    main()
