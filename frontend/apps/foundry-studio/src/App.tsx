import { Button } from "@foundry/ui";

function App() {
  return (
    <main className="studio">
      <header className="studio-header">
        <a className="studio-brand" href="/">
          <span className="studio-mark">F</span>
          <span>FOUNDRY STUDIO</span>
        </a>

        <span className="studio-environment">LOCAL ENVIRONMENT</span>
      </header>

      <section className="studio-content">
        <div className="studio-kicker">PLATFORM ENGINEERING / 001</div>

        <h1>
          Understand.
          <br />
          <span>Compose.</span>
          <br />
          Create.
        </h1>

        <p>
          The engineering workspace for shaping intelligent systems.
          Inspect the runtime, configure models, define agents, and
          understand how the platform works.
        </p>

        <div className="studio-actions">
          <Button>Studio foundation</Button>
          <Button
            variant="secondary"
            onClick={() => window.location.assign("/agentverse/")}
          >
            Open AgentVerse
          </Button>
        </div>

        <div className="studio-meta">
          <div>
            <span className="meta-label">RUNTIME</span>
            <span className="meta-value">LOCAL / EMBEDDED</span>
          </div>

          <div>
            <span className="meta-label">PLATFORM</span>
            <span className="meta-value">AI FOUNDRY V2</span>
          </div>

          <div>
            <span className="meta-label">STATUS</span>
            <span className="meta-value status-ready">FOUNDATION</span>
          </div>
        </div>
      </section>

      <footer className="studio-footer">
        <span>ENGINEERING WORKSPACE</span>
        <span>BUILD THE INTELLIGENCE LAYER</span>
      </footer>
    </main>
  );
}

export default App;