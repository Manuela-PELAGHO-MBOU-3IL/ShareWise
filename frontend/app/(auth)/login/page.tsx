import type { Metadata } from "next";
import { Suspense } from "react";
import AuthFrame from "../AuthFrame";
import AuthForm from "../AuthForm";

export const metadata: Metadata = { title: "Log in | ShareWise" };

// AuthForm reads ?next= from the URL, so it is rendered inside Suspense (cacheComponents).
export default function LoginPage() {
  return (
    <AuthFrame>
      <Suspense>
        <AuthForm mode="login" />
      </Suspense>
    </AuthFrame>
  );
}
