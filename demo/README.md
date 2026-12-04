# Demo: Goals & Funds AI Assistant

A local LLM (Ollama, `qwen2.5:3b`) answers questions about your goals and funds by calling the API's own
**MCP tools** through **Spring AI**. Everything runs on one laptop.

🎬 **Video:** [goals-funds-ai-demo.mp4](goals-funds-ai-demo.mp4) (46 s). The screenshots below show the same steps.

### 1. The dashboard
Live numbers from the REST API: number of goals, the highest goal, money funded and overall progress,
plus a progress bar for each goal (👑 marks the highest one).

![Dashboard](screenshots/01-dashboard.png)

### 2. "Which goal has the highest amount?"
The model calls the MCP tool **`getHighestGoal`**, so the answer comes from the database, not from the model's memory.

![Highest goal answered with getHighestGoal](screenshots/02-highest-goal.png)

### 3. "Which fund is the highest paid?"
This time the model picks **`getHighestFund`**.

![Highest paid fund answered with getHighestFund](screenshots/03-highest-fund.png)

### 4. How it works
While the model thinks, each step of the trip lights up:
the page → Spring AI → Ollama → MCP server → database.

![How it works strip](screenshots/04-how-it-works.png)

### 5. The AI can also create data
"Create a goal called Holiday in Bali for 2500": the model calls **`createGoal`**, and the cards and chart refresh.

![New goal created through createGoal](screenshots/05-create-goal.png)

### 6. The whole page

![Full page](screenshots/06-full-page.png)

---

Screenshots are 2x (Retina) PNGs. To make them again with the app running: `demo/capture_screenshots.py`;
for the video: `demo/record_demo.py` (setup steps at the top of each file).

© 2026 AnnInTech. All rights reserved.
