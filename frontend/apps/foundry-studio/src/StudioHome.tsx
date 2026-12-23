
import { Button } from "@foundry/ui";

type Capability = {
  title: string;
  description: string;
  category: string;
  icon: string;
  status: "available" | "planned";
  href?: string;
};

const capabilities: Capability[] = [
  {
    title: "Model Laboratory",
    description:
      "Connect model providers, discover available models and prepare intelligence for your experiments.",
    category: "MODEL INTELLIGENCE",
    icon: "◈",
    status: "available",
    href: "/studio/model-lab/",
  },
  {
    title: "Agent Laboratory",
    description:
      "Design, configure and experiment with autonomous AI agents.",
    category: "AGENT ENGINEERING",
    icon: "⌘",
    status: "planned",
  },
  {
    title: "Context & Memory",
    description:
      "Explore context engineering, knowledge sources and persistent memory.",
    category: "KNOWLEDGE SYSTEMS",
    icon: "◎",
    status: "planned",
  },
  {
    title: "Workflow Laboratory",
    description:
      "Design and orchestrate multi-step AI workflows and executions.",
    category: "ORCHESTRATION",
    icon: "⌁",
    status: "planned",
  },
  {
    title: "Tools & Integrations",
    description:
      "Connect models and agents to tools, services and external capabilities.",
    category: "EXTENSIBILITY",
    icon: "⌗",
    status: "planned",
  },
  {
    title: "Observability",
    description:
      "Understand execution traces, performance, token usage and system behaviour.",
    category: "INTELLIGENCE OPERATIONS",
    icon: "⌁",
    status: "planned",
  },
];

function CapabilityCard({ capability }: { capability: Capability }) {
  const content = (
    <>
      <div className="home-capability-top">
        <span className="home-capability-icon">{capability.icon}</span>
        <span
          className={`home-capability-status ${
            capability.status === "available" ? "available" : ""
          }`}
        >
          <span />
          {capability.status === "available" ? "AVAILABLE" : "COMING LATER"}
        </span>
      </div>

      <div className="home-capability-category">{capability.category}</div>
      <h3>{capability.title}</h3>
      <p>{capability.description}</p>

      <div className="home-capability-action">
        {capability.status === "available" ? (
          <>
            Open laboratory <span aria-hidden="true">↗</span>
          </>
        ) : (
          "Capability planned"
        )}
      </div>
    </>
  );

  if (capability.href) {
    return (
      <a className="home-capability-card interactive" href={capability.href}>
        {content}
      </a>
    );
  }

  return <article className="home-capability-card">{content}</article>;
}

export default function StudioHome() {
  return (
    <main className="studio">
      <header className="studio-header">
        <a className="studio-brand" href="/studio/" aria-label="Foundry Studio home">
          <span className="studio-mark">F</span>
          <span>AI FOUNDRY</span>
        </a>

        <nav className="studio-nav" aria-label="Studio navigation">
          <a className="nav-item active" href="/studio/" aria-current="page">
            Home
          </a>
          <a className="nav-item" href="/agentverse/">
            AgentVerse
          </a>
        </nav>

        <div className="studio-environment">
          <span className="environment-dot" />
          LOCAL ENVIRONMENT
        </div>
      </header>

      <div className="studio-home-shell">
        <section className="home-hero">
          <div className="home-hero-copy">
            <div className="eyebrow">
              <span className="eyebrow-line" />
              YOUR AI ENGINEERING WORKSPACE
            </div>

            <h1>
              Build anything.
              <br />
              <span>Understand everything.</span>
            </h1>

            <p>
              Your personal environment for exploring models, engineering
              intelligent agents and building the next generation of AI
              applications.
            </p>

            <div className="home-hero-actions">
              <Button
                onClick={() => {
                  window.location.assign("/studio/model-lab/");
                }}
              >
                Explore Model Laboratory <span className="home-button-arrow">↗</span>
              </Button>
              <a href="/agentverse/" className="home-secondary-link">
                Open AgentVerse <span aria-hidden="true">→</span>
              </a>
            </div>
          </div>

          <div className="home-hero-visual" aria-hidden="true">
            <div className="home-visual-orbit orbit-outer" />
            <div className="home-visual-orbit orbit-middle" />
            <div className="home-visual-orbit orbit-inner" />
            <div className="home-visual-core">
              <span>F</span>
            </div>
            <span className="home-visual-node node-one">MODEL</span>
            <span className="home-visual-node node-two">AGENT</span>
            <span className="home-visual-node node-three">CONTEXT</span>
            <span className="home-visual-node node-four">TOOLS</span>
          </div>
        </section>

        <section className="home-section">
          <div className="home-section-heading">
            <div>
              <div className="section-kicker">THE FOUNDRY WORKSPACE</div>
              <h2>Explore your capabilities.</h2>
              <p>
                Focused environments for every stage of AI engineering.
              </p>
            </div>
            <span className="home-section-index">01 / CAPABILITIES</span>
          </div>

          <div className="home-capability-grid">
            {capabilities.map((capability) => (
              <CapabilityCard
                key={capability.title}
                capability={capability}
              />
            ))}
          </div>
        </section>

        <section className="home-bottom-grid">
          <article className="home-platform-card">
            <div className="section-kicker">PLATFORM FOUNDATION</div>
            <h2>Local-first by design.</h2>
            <p>
              AI Foundry runs in your environment. Your models, experiments
              and engineering workspace remain under your control.
            </p>
            <div className="home-platform-status">
              <span className="environment-dot" />
              LOCAL RUNTIME
            </div>
          </article>

          <article className="home-next-card">
            <div className="section-kicker">GET STARTED</div>
            <h2>Begin with a model.</h2>
            <p>
              Explore your installed models and choose the intelligence
              you want to experiment with.
            </p>
            <a href="/studio/model-lab/" className="home-text-link">
              Open Model Laboratory <span aria-hidden="true">↗</span>
            </a>
          </article>
        </section>

        <footer className="studio-footer">
          <span>AI FOUNDRY V2 · FOUNDRY STUDIO</span>
          <span>BUILD ANYTHING. UNDERSTAND EVERYTHING.</span>
        </footer>
      </div>
    </main>
  );
}
