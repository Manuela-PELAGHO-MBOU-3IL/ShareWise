import type { Metadata } from "next";
import { Suspense } from "react";
import AuthFrame from "../AuthFrame";
import AuthForm from "../AuthForm";

export const metadata: Metadata = { title: "Create an account | ShareWise" };

export default function RegisterPage() {
  return (
    <AuthFrame>
      <Suspense>
        <AuthForm mode="register" />
      </Suspense>
    </AuthFrame>
  );
}
