import { NextResponse, type NextRequest } from "next/server";

// Runs before each page. Without a session cookie, the visitor is sent to the login page
// (and comes back to the page they wanted afterwards). A logged-in visitor does not need
// the login or sign-up page. The backend still checks the session on every API call.
export function proxy(request: NextRequest) {
  const { pathname, search } = request.nextUrl;
  const loggedIn = request.cookies.has("sw_session");
  const authPage = pathname.startsWith("/login") || pathname.startsWith("/register");

  if (authPage) {
    return loggedIn ? NextResponse.redirect(new URL("/groups", request.url)) : NextResponse.next();
  }
  if (!loggedIn) {
    const login = new URL("/login", request.url);
    login.searchParams.set("next", pathname + search);
    return NextResponse.redirect(login);
  }
  return NextResponse.next();
}

export const config = {
  // Not for API routes, Next.js files, the favicon or invitation links (public).
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico|invite).*)"],
};
