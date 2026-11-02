
"use client";

import { useEffect, useState } from "react";

export default function Home() {
  const [message, setMessage] = useState("Connexion au backend...");

  useEffect(() => {
    fetch("http://localhost:8080/api/health")
      .then((response) => {
        if (!response.ok) {
          throw new Error("Erreur lors de la connexion");
        }
        return response.json();
      })
      .then((data) => {
        setMessage(data.message);
      })
      .catch(() => {
        setMessage("Impossible de contacter le backend.");
      });
  }, []);

  return (
    <main style={{ padding: "40px", fontFamily: "Arial" }}>
      <h1>ShareWise</h1>
      <h2>Test de communication Frontend / Backend</h2>
      <p>{message}</p>
    </main>
  );
}
