import { NextResponse, connection } from "next/server";

// L'adresse du backend vient d'une variable d'environnement.
// Si elle n'existe pas (sur ton PC), on utilise localhost:8080.
const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

// Cette fonction s'exécute sur le SERVEUR Next.js, pas dans le navigateur,
// chaque fois que quelqu'un demande GET /api/health.
export async function GET() {
  await connection(); // « ne mets pas cette réponse en cache, recalcule-la à chaque fois »

  try {
    const response = await fetch(`${BACKEND_URL}/api/health`, { cache: "no-store" });

    if (!response.ok) {
      return NextResponse.json(
        { error: "Le backend a répondu avec une erreur" },
        { status: response.status }
      );
    }

    const data = await response.json();
    return NextResponse.json(data); // on renvoie au navigateur ce que le backend a répondu
  } catch (error) {
    console.error("Backend injoignable :", error);
    return NextResponse.json({ error: "Backend injoignable" }, { status: 502 });
  }
}