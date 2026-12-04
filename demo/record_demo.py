# Re-record the demo video (app must be running on :8080 with Ollama):
#   python3 -m venv /tmp/demo-venv && /tmp/demo-venv/bin/pip install playwright imageio-ffmpeg
#   /tmp/demo-venv/bin/playwright install ffmpeg
#   /tmp/demo-venv/bin/python demo/record_demo.py demo/goals-funds-ai-demo.mp4
# Uses your installed Google Chrome; a Chrome window opens off-screen while it records (~45 s).
"""Records a scripted demo of http://localhost:8080/assistant.html and saves it as MP4."""
import glob, os, subprocess, sys, time
import imageio_ffmpeg
from playwright.sync_api import sync_playwright

OUT_MP4 = sys.argv[1]
WORK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "video-raw")
os.makedirs(WORK, exist_ok=True)
for f in glob.glob(os.path.join(WORK, "*")):
    os.remove(f)

SIZE = {"width": 1280, "height": 800}

CAPTION_JS = """
(text) => {
  let el = document.getElementById('demo-caption');
  if (!el) {
    el = document.createElement('div');
    el.id = 'demo-caption';
    el.style.cssText = 'position:fixed;left:50%;bottom:26px;transform:translateX(-50%);z-index:9999;' +
      'padding:12px 22px;border-radius:14px;font:600 17px system-ui,sans-serif;color:#fff;' +
      'background:linear-gradient(135deg,rgba(139,92,246,.95),rgba(255,95,162,.95));' +
      'box-shadow:0 10px 30px rgba(0,0,0,.4);transition:opacity .4s;max-width:80%;text-align:center';
    document.body.appendChild(el);
  }
  el.style.opacity = text ? '1' : '0';
  if (text) el.textContent = text;
}
"""


def caption(page, text, hold=0.0):
    page.evaluate(CAPTION_JS, text)
    if hold:
        page.wait_for_timeout(int(hold * 1000))


def scroll_to(page, y, steps=25):
    start = page.evaluate("window.scrollY")
    for i in range(1, steps + 1):
        page.evaluate(f"window.scrollTo(0, {start + (y - start) * i / steps})")
        page.wait_for_timeout(30)


def answers(page):
    return page.locator(".msg.ai .meta").count()


def ask_chip(page, text):
    before = answers(page)
    page.locator(".chip", has_text=text).hover()
    page.wait_for_timeout(600)
    page.locator(".chip", has_text=text).click()
    page.wait_for_function(f"document.querySelectorAll('.msg.ai .meta').length > {before}", timeout=60000)
    page.wait_for_timeout(2200)


with sync_playwright() as p:
    browser = p.chromium.launch(channel="chrome", headless=False, args=["--window-position=-3000,0"])
    context = browser.new_context(viewport=SIZE, record_video_dir=WORK, record_video_size=SIZE,
                                  device_scale_factor=1)
    page = context.new_page()
    page.goto("http://localhost:8080/assistant.html")
    page.wait_for_selector(".fill")
    page.wait_for_timeout(1500)

    caption(page, "Goals & Funds AI Assistant: Spring Boot + Spring AI + MCP + Ollama", 3.0)
    caption(page, "Live dashboard from the REST API: goals, highest goal, money funded, progress", 3.5)
    page.locator(".bars").hover()
    caption(page, "Progress per goal; the crown marks the highest goal", 3.0)

    caption(page, "Ask in plain English: the local LLM picks an MCP tool to answer", 2.0)
    page.evaluate("document.querySelector('.flow').scrollIntoView({behavior:'instant', block:'end'})")
    scroll_to(page, 0, 1)
    ask_chip(page, "Which goal has the highest amount?")
    caption(page, "The model called the MCP tool getHighestGoal: the answer comes from real data", 3.5)

    caption(page, "Next: which fund is the highest paid?", 1.5)
    ask_chip(page, "Which fund is the highest paid?")
    caption(page, "getHighestFund: the biggest single payment", 3.0)

    caption(page, "The AI can also create data. Typing a request...", 1.0)
    box = page.locator("#question")
    box.click()
    box.type("Create a goal called Holiday in Bali for 2500", delay=55)
    page.wait_for_timeout(500)
    before = answers(page)
    page.locator("#askBtn").click()
    # show the "How it works" strip lighting up while the model works
    scroll_to(page, 420)
    caption(page, "How it works: page → Spring AI → Ollama → MCP server → database", 0)
    page.wait_for_function(f"document.querySelectorAll('.msg.ai .meta').length > {before}", timeout=60000)
    page.wait_for_timeout(1800)
    scroll_to(page, 0)
    caption(page, "createGoal ran through MCP, and the dashboard refreshed with the new goal", 4.0)

    scroll_to(page, 2000)
    caption(page, "© AnnInTech · All rights reserved", 3.5)
    caption(page, "")
    page.wait_for_timeout(800)

    video_path = page.video.path()
    context.close()
    browser.close()

ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
subprocess.run([ffmpeg, "-y", "-loglevel", "error", "-i", video_path, "-c:v", "libx264", "-preset", "slow",
                "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart", OUT_MP4], check=True)
print("saved", OUT_MP4)
