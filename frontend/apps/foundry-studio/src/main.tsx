
import React from "react";
import ReactDOM from "react-dom/client";
import "@foundry/design-tokens/tokens.css";
import App from "./App";
import StudioHome from "./StudioHome";
import "./app.css";

const isModelLaboratory = window.location.pathname.startsWith(
  "/studio/model-lab",
);

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    {isModelLaboratory ? <App /> : <StudioHome />}
  </React.StrictMode>,
);
