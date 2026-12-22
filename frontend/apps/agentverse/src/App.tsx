import { Button } from "@foundry/ui";

function App() {
  return (
    <main className="agentverse">
      <header className="topbar">
        <a className="brand" href="/">
          <span className="brand-mark">F</span>
          <span>AI FOUNDRY</span>
        </a>

        <span className="product-label">AGENTVERSE</span>

        <span className="runtime-status">
          <span className="status-dot" />
          PLATFORM FOUNDATION
        </span>
      </header>

      <section className="hero">
        <div className="hero-copy">
          <div className="eyebrow">
            <span className="eyebrow-line" />
            YOUR INTELLIGENCE WORKSPACE
          </div>

          <h1>
            Work becomes
            <br />
            <span>possibility.</span>
          </h1>

          <p className="hero-description">
            A new kind of workforce is taking shape.
            Build a team of intelligent agents, give them meaningful
            missions, and direct the work that moves you forward.
          </p>

          <div className="hero-actions">
            <Button>Workspace foundation</Button>
            <Button variant="secondary">Explore the platform</Button>
          </div>

          <div className="hero-footnote">
            <span>01</span>
            <span>THE BEGINNING OF AGENTVERSE</span>
          </div>
        </div>

        <div className="visual-panel" aria-label="Abstract illustration of an AI workforce">
          <div className="orbit orbit-one" />
          <div className="orbit orbit-two" />
          <div className="orbit orbit-three" />

          <div className="core-node">
            <span>F</span>
          </div>

          <div className="orbit-node node-one">A</div>
          <div className="orbit-node node-two">R</div>
          <div className="orbit-node node-three">S</div>
          <div className="orbit-node node-four">+</div>

          <div className="visual-caption">
            <span>WORKFORCE SYSTEM</span>
            <span>FOUNDATION / 001</span>
          </div>
        </div>
      </section>

      <footer className="bottom-bar">
        <span>PERSONAL INTELLIGENCE. COMPOSED.</span>
        <span>AI FOUNDRY V2 · LOCAL RUNTIME</span>
      </footer>
    </main>
  );
}

export default App;