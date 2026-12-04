# Takes high-quality (2x, "Retina") PNG screenshots of each demo step into demo/screenshots/.
# The app must be running on :8080 with Ollama. Same setup as record_demo.py:
#   python3 -m venv /tmp/demo-venv && /tmp/demo-venv/bin/pip install playwright
#   /tmp/demo-venv/bin/python demo/capture_screenshots.py
# Uses your installed Google Chrome (headless, nothing appears on screen).
# © 2026 AnnInTech. All rights reserved.
import os
from playwright.sync_api import sync_playwright

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "screenshots")
os.makedirs(OUT, exist_ok=True)
URL = "http://localhost:8080/assistant.html"


def shot(target, name):
    path = os.path.join(OUT, name)
    target.screenshot(path=path)
    print("saved", path)


def answers(page):
    return page.locator(".msg.ai .meta").count()


def ask(page, question, typed=False):
    before = answers(page)
    if typed:
        page.fill("#question", question)
        page.click("#askBtn")
    else:
        page.locator(".chip", has_text=question).click()
    return before


def wait_answer(page, before):
    page.wait_for_function(f"document.querySelectorAll('.msg.ai .meta').length > {before}", timeout=60000)
    page.wait_for_timeout(2000)   # let the cards and chart finish animating


with sync_playwright() as p:
    browser = p.chromium.launch(channel="chrome", headless=True)
    page = browser.new_page(viewport={"width": 1280, "height": 800}, device_scale_factor=2)
    page.goto(URL)
    page.wait_for_selector(".fill")
    page.wait_for_timeout(1800)

    # 1. The dashboard before any question
    shot(page, "01-dashboard.png")

    # 2. Highest goal: the model calls getHighestGoal
    wait_answer(page, ask(page, "Which goal has the highest amount?"))
    shot(page.locator("section.grid"), "02-highest-goal.png")

    # 3. Highest paid fund: the model calls getHighestFund
    wait_answer(page, ask(page, "Which fund is the highest paid?"))
    shot(page.locator("section.grid"), "03-highest-fund.png")

    # 4. "How it works" lighting up while the model is thinking
    before = ask(page, "Create a goal called Holiday in Bali for 2500", typed=True)
    page.wait_for_selector(".step.on")
    page.wait_for_timeout(500)
    shot(page.locator("section.flow"), "04-how-it-works.png")

    # 5. The model created a goal through MCP; cards and chart refreshed
    wait_answer(page, before)
    page.evaluate("window.scrollTo(0, 0)")
    shot(page, "05-create-goal.png")

    # 6. The whole page, footer included. The background is "fixed" to the window, so instead of a
    #    full_page screenshot we make the window as tall as the page.
    height = page.evaluate("document.documentElement.scrollHeight")
    page.set_viewport_size({"width": 1280, "height": height})
    page.wait_for_timeout(800)
    shot(page, "06-full-page.png")

    browser.close()
