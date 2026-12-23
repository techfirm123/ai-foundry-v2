import { useCallback, useEffect, useMemo, useState } from "react";
import { Button } from "@foundry/ui";

type Provider = {
  providerId: string;
};

type ProviderHealth = {
  providerId: string;
  status: "AVAILABLE" | "UNAVAILABLE";
  detail: string | null;
};

type Model = {
  providerId: string;
  modelId: string;
  displayName: string;
  description: string | null;
};

type ApiError = {
  code?: string;
  message?: string;
};

type HealthState = "LOADING" | "AVAILABLE" | "UNAVAILABLE" | "UNKNOWN";

async function fetchApi<T>(path: string): Promise<T> {
  const response = await fetch(path, {
    headers: {
      Accept: "application/json",
    },
  });

  if (!response.ok) {
    let message = `Request failed (${response.status})`;

    try {
      const error = (await response.json()) as ApiError;
      if (error.message) {
        message = error.message;
      }
    } catch {
      // Keep the HTTP status message when the response is not JSON.
    }

    throw new Error(message);
  }

  return (await response.json()) as T;
}

function formatProviderName(providerId: string): string {
  return providerId
    .split(/[-_]/)
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(" ");
}

function App() {
  const [providers, setProviders] = useState<Provider[]>([]);
  const [selectedProvider, setSelectedProvider] = useState("");
  const [health, setHealth] = useState<ProviderHealth | null>(null);
  const [healthState, setHealthState] = useState<HealthState>("UNKNOWN");

  const [models, setModels] = useState<Model[]>([]);
  const [selectedModelId, setSelectedModelId] = useState("");
  const [search, setSearch] = useState("");

  const [providersLoading, setProvidersLoading] = useState(true);
  const [modelsLoading, setModelsLoading] = useState(false);
  const [providersError, setProvidersError] = useState("");
  const [modelsError, setModelsError] = useState("");

  const loadProviders = useCallback(async () => {
    setProvidersLoading(true);
    setProvidersError("");

    try {
      const result = await fetchApi<Provider[]>("/api/v1/model-lab/providers");

      setProviders(result);

      setSelectedProvider((current) => {
        if (current && result.some((provider) => provider.providerId === current)) {
          return current;
        }

        return result[0]?.providerId ?? "";
      });
    } catch (error) {
      setProvidersError(
        error instanceof Error ? error.message : "Unable to load providers.",
      );
    } finally {
      setProvidersLoading(false);
    }
  }, []);

  const loadProviderData = useCallback(async (providerId: string) => {
    if (!providerId) {
      setHealth(null);
      setHealthState("UNKNOWN");
      setModels([]);
      setSelectedModelId("");
      return;
    }

    setModelsLoading(true);
    setModelsError("");
    setHealth(null);
    setHealthState("LOADING");

    const healthRequest = fetchApi<ProviderHealth>(
      `/api/v1/model-lab/providers/${encodeURIComponent(providerId)}/health`,
    );

    const modelsRequest = fetchApi<Model[]>(
      `/api/v1/model-lab/providers/${encodeURIComponent(providerId)}/models`,
    );

    const [healthResult, modelsResult] = await Promise.allSettled([
      healthRequest,
      modelsRequest,
    ]);

    if (healthResult.status === "fulfilled") {
      setHealth(healthResult.value);
      setHealthState(healthResult.value.status);
    } else {
      setHealthState("UNAVAILABLE");
      setHealth(null);
    }

    if (modelsResult.status === "fulfilled") {
      setModels(modelsResult.value);

      setSelectedModelId((current) => {
        if (current && modelsResult.value.some((model) => model.modelId === current)) {
          return current;
        }

        return modelsResult.value[0]?.modelId ?? "";
      });
    } else {
      setModels([]);
      setSelectedModelId("");
      setModelsError(
        modelsResult.reason instanceof Error
          ? modelsResult.reason.message
          : "Unable to discover models.",
      );
    }

    setModelsLoading(false);
  }, []);

  useEffect(() => {
    void loadProviders();
  }, [loadProviders]);

  useEffect(() => {
    let active = true;

    async function load() {
      if (!selectedProvider) {
        setHealth(null);
        setHealthState("UNKNOWN");
        setModels([]);
        setSelectedModelId("");
        return;
      }

      setModelsLoading(true);
      setModelsError("");
      setHealth(null);
      setHealthState("LOADING");

      const healthRequest = fetchApi<ProviderHealth>(
        `/api/v1/model-lab/providers/${encodeURIComponent(selectedProvider)}/health`,
      );

      const modelsRequest = fetchApi<Model[]>(
        `/api/v1/model-lab/providers/${encodeURIComponent(selectedProvider)}/models`,
      );

      const [healthResult, modelsResult] = await Promise.allSettled([
        healthRequest,
        modelsRequest,
      ]);

      if (!active) {
        return;
      }

      if (healthResult.status === "fulfilled") {
        setHealth(healthResult.value);
        setHealthState(healthResult.value.status);
      } else {
        setHealthState("UNAVAILABLE");
        setHealth(null);
      }

      if (modelsResult.status === "fulfilled") {
        setModels(modelsResult.value);
        setSelectedModelId((current) => {
          if (
            current &&
            modelsResult.value.some((model) => model.modelId === current)
          ) {
            return current;
          }

          return modelsResult.value[0]?.modelId ?? "";
        });
      } else {
        setModels([]);
        setSelectedModelId("");
        setModelsError(
          modelsResult.reason instanceof Error
            ? modelsResult.reason.message
            : "Unable to discover models.",
        );
      }

      setModelsLoading(false);
    }

    void load();

    return () => {
      active = false;
    };
  }, [selectedProvider]);

  const filteredModels = useMemo(() => {
    const query = search.trim().toLowerCase();

    if (!query) {
      return models;
    }

    return models.filter(
      (model) =>
        model.modelId.toLowerCase().includes(query) ||
        model.displayName.toLowerCase().includes(query) ||
        (model.description ?? "").toLowerCase().includes(query),
    );
  }, [models, search]);

  const selectedModel = models.find(
    (model) => model.modelId === selectedModelId,
  );

  const handleRefresh = () => {
    void loadProviders();
    if (selectedProvider) {
      void loadProviderData(selectedProvider);
    }
  };

  return (
    <main className="studio">
      <header className="studio-header">
        <a className="studio-brand" href="/">
          <span className="studio-mark">F</span>
          <span>AI FOUNDRY</span>
        </a>

        <nav className="studio-nav" aria-label="Studio navigation">
          <a className="nav-item active" href="/studio/model-lab/">
            Model Laboratory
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

      <div className="studio-shell">
        <section className="page-heading">
          <div>
            <div className="eyebrow">
              <span className="eyebrow-line" />
              FOUNDRY STUDIO / MODEL LABORATORY
            </div>

            <h1>
              Model <span>Laboratory.</span>
            </h1>

            <p>
              Explore your model providers, discover available models, and
              choose the intelligence powering your experiments.
            </p>
          </div>

          <div className="heading-actions">
            <Button
              variant="secondary"
              onClick={handleRefresh}
              disabled={providersLoading || modelsLoading}
            >
              <span className="refresh-icon">↻</span>
              Refresh
            </Button>
          </div>
        </section>

        <section className="overview-grid" aria-label="Model laboratory overview">
          <article className="overview-card">
            <div className="overview-label">PROVIDERS</div>
            <div className="overview-value">
              {providersLoading ? "—" : providers.length.toString().padStart(2, "0")}
            </div>
            <div className="overview-footnote">Configured connections</div>
          </article>

          <article className="overview-card">
            <div className="overview-label">AVAILABLE MODELS</div>
            <div className="overview-value">
              {modelsLoading ? "—" : models.length.toString().padStart(2, "0")}
            </div>
            <div className="overview-footnote">Discovered in selected provider</div>
          </article>

          <article className="overview-card">
            <div className="overview-label">ACTIVE PROVIDER</div>
            <div className="overview-value overview-provider">
              {selectedProvider
                ? formatProviderName(selectedProvider)
                : "—"}
            </div>
            <div className="overview-footnote">Current laboratory context</div>
          </article>

          <article className="overview-card">
            <div className="overview-label">CONNECTION</div>
            <div className="overview-connection">
              <span
                className={`status-indicator status-${healthState.toLowerCase()}`}
              />
              <span>
                {healthState === "LOADING"
                  ? "Checking"
                  : healthState === "AVAILABLE"
                    ? "Connected"
                    : healthState === "UNAVAILABLE"
                      ? "Unavailable"
                      : "Unknown"}
              </span>
            </div>
            <div className="overview-footnote">Provider health</div>
          </article>
        </section>

        {providersError && (
          <div className="error-banner" role="alert">
            <div>
              <strong>Unable to reach the model catalogue</strong>
              <span>{providersError}</span>
            </div>
            <Button variant="secondary" onClick={() => void loadProviders()}>
              Retry
            </Button>
          </div>
        )}

        <section className="laboratory-layout">
          <aside className="provider-panel">
            <div className="panel-heading">
              <div>
                <div className="section-kicker">CONNECTIONS</div>
                <h2>Providers</h2>
              </div>
              <span className="panel-count">{providers.length}</span>
            </div>

            {providersLoading ? (
              <div className="panel-message">
                <span className="loading-spinner" />
                Loading providers...
              </div>
            ) : providers.length === 0 ? (
              <div className="empty-state compact">
                <span className="empty-symbol">◇</span>
                <strong>No providers configured</strong>
                <p>Configure a provider to begin discovering models.</p>
              </div>
            ) : (
              <div className="provider-list">
                {providers.map((provider) => {
                  const active = provider.providerId === selectedProvider;

                  return (
                    <button
                      type="button"
                      key={provider.providerId}
                      className={`provider-item ${active ? "selected" : ""}`}
                      onClick={() => setSelectedProvider(provider.providerId)}
                      aria-pressed={active}
                    >
                      <span className="provider-icon">
                        {provider.providerId === "ollama" ? "O" : "◈"}
                      </span>

                      <span className="provider-copy">
                        <strong>{formatProviderName(provider.providerId)}</strong>
                        <small>
                          {active ? "Selected provider" : "Model provider"}
                        </small>
                      </span>

                      <span
                        className={`provider-status ${
                          active ? `status-${healthState.toLowerCase()}` : ""
                        }`}
                        aria-label={active ? healthState : "Not selected"}
                      />
                    </button>
                  );
                })}
              </div>
            )}

            <div className="provider-panel-footer">
              <span className="footer-indicator" />
              Provider discovery is runtime-managed
            </div>
          </aside>

          <section className="catalogue-panel">
            <div className="catalogue-heading">
              <div>
                <div className="section-kicker">DISCOVERY</div>
                <h2>Model catalogue</h2>
                <p>
                  {selectedProvider
                    ? `Models available through ${formatProviderName(selectedProvider)}`
                    : "Select a provider to discover its models."}
                </p>
              </div>

              <div className="catalogue-count">
                <strong>{filteredModels.length.toString().padStart(2, "0")}</strong>
                <span>MODELS</span>
              </div>
            </div>

            <div className="catalogue-toolbar">
              <label className="search-box">
                <span className="search-icon">⌕</span>
                <input
                  type="search"
                  placeholder="Search models..."
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  disabled={modelsLoading || models.length === 0}
                  aria-label="Search models"
                />
                <span className="search-shortcut">FILTER</span>
              </label>

              <span className="catalogue-provider">
                <span className="status-indicator status-available" />
                {selectedProvider || "NO PROVIDER"}
              </span>
            </div>

            {modelsLoading ? (
              <div className="catalogue-state">
                <span className="loading-spinner" />
                <strong>Discovering models</strong>
                <p>Connecting to the selected provider...</p>
              </div>
            ) : modelsError ? (
              <div className="catalogue-state error-state" role="alert">
                <span className="empty-symbol">!</span>
                <strong>Model discovery failed</strong>
                <p>{modelsError}</p>
                <Button
                  variant="secondary"
                  onClick={() => void loadProviderData(selectedProvider)}
                >
                  Try again
                </Button>
              </div>
            ) : models.length === 0 ? (
              <div className="catalogue-state">
                <div className="empty-illustration">
                  <span className="empty-orbit orbit-a" />
                  <span className="empty-orbit orbit-b" />
                  <span className="empty-core">F</span>
                </div>
                <strong>No models discovered</strong>
                <p>
                  {selectedProvider
                    ? "This provider is connected, but no installed models were returned."
                    : "Choose a provider to inspect its available models."}
                </p>
              </div>
            ) : filteredModels.length === 0 ? (
              <div className="catalogue-state">
                <span className="empty-symbol">⌕</span>
                <strong>No matching models</strong>
                <p>Try a different search term.</p>
              </div>
            ) : (
              <div className="model-grid">
                {filteredModels.map((model, index) => {
                  const active = model.modelId === selectedModelId;

                  return (
                    <button
                      type="button"
                      className={`model-card ${active ? "selected" : ""}`}
                      key={`${model.providerId}:${model.modelId}`}
                      onClick={() => setSelectedModelId(model.modelId)}
                      aria-pressed={active}
                    >
                      <div className="model-card-top">
                        <span className="model-symbol">
                          {index % 2 === 0 ? "◈" : "◇"}
                        </span>
                        {active && <span className="selected-label">SELECTED</span>}
                      </div>

                      <strong className="model-name">{model.displayName}</strong>
                      <span className="model-id">{model.modelId}</span>

                      <div className="model-card-bottom">
                        <span>{model.providerId}</span>
                        <span className="model-arrow">↗</span>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </section>
        </section>

        <section className="selection-panel">
          <div className="selection-visual">
            <div className="selection-orbit orbit-one" />
            <div className="selection-orbit orbit-two" />
            <div className="selection-core">F</div>
          </div>

          <div className="selection-copy">
            <div className="section-kicker">CURRENT SELECTION</div>
            <h2>{selectedModel?.displayName ?? "No model selected"}</h2>
            <p>
              {selectedModel?.description ??
                (selectedModel
                  ? "Selected model from the current provider."
                  : "Select an available model from the catalogue to inspect it here.")}
            </p>
            {selectedModel && (
              <div className="selection-metadata">
                <span>
                  <small>PROVIDER</small>
                  <strong>{selectedModel.providerId}</strong>
                </span>
                <span>
                  <small>MODEL ID</small>
                  <strong>{selectedModel.modelId}</strong>
                </span>
              </div>
            )}
          </div>

          <div className="selection-state">
            <span className="selection-state-label">LABORATORY STATE</span>
            <span className={`selection-state-value ${selectedModel ? "active" : ""}`}>
              <span className="status-indicator status-available" />
              {selectedModel ? "MODEL SELECTED" : "AWAITING SELECTION"}
            </span>
            <span className="selection-state-note">
              Selection is local to this session
            </span>
          </div>
        </section>

        {health?.detail && (
          <div className="provider-detail">
            <span className="section-kicker">PROVIDER DIAGNOSTIC</span>
            <span>{health.detail}</span>
          </div>
        )}

        <footer className="studio-footer">
          <span>AI FOUNDRY V2 · MODEL LABORATORY</span>
          <span>LOCAL INTELLIGENCE INFRASTRUCTURE</span>
        </footer>
      </div>
    </main>
  );
}

export default App;
