import crypto from "crypto";
import bcrypt from "bcryptjs";
import { cookies } from "next/headers";

export const ADMIN_SESSION_COOKIE = "myfit_admin_session";
const SESSION_MAX_AGE_SEC = 60 * 60 * 12; // 12 hours

function getAdminEmail(): string | undefined {
  const raw = process.env.ADMIN_EMAIL?.trim().toLowerCase();
  return raw || undefined;
}

function getAdminPasswordHash(): string | undefined {
  const b64 = process.env.ADMIN_PASSWORD_HASH_B64?.trim();
  if (b64) {
    try {
      const decoded = Buffer.from(b64, "base64").toString("utf8").trim();
      if (decoded.startsWith("$2")) return decoded;
    } catch {
      return undefined;
    }
  }
  const raw = process.env.ADMIN_PASSWORD_HASH?.trim();
  return raw && raw.startsWith("$2") ? raw : undefined;
}

function getSessionSecret(): string | undefined {
  const s = process.env.ADMIN_SESSION_SECRET?.trim();
  return s && s.length >= 16 ? s : undefined;
}

export async function verifyEnvAdminCredentials(
  email: string,
  password: string
): Promise<{ valid: boolean; email?: string }> {
  const configuredEmail = getAdminEmail();
  const configuredHash = getAdminPasswordHash();
  if (!configuredEmail || !configuredHash) return { valid: false };

  const normalized = email.trim().toLowerCase();
  const emailBufA = Buffer.from(normalized);
  const emailBufB = Buffer.from(configuredEmail);
  const emailMatches =
    emailBufA.length === emailBufB.length &&
    crypto.timingSafeEqual(emailBufA, emailBufB);

  // Always run bcrypt compare to keep timing uniform.
  const passMatches = await bcrypt.compare(password, configuredHash);

  if (emailMatches && passMatches) {
    return { valid: true, email: configuredEmail };
  }
  return { valid: false };
}

function signPayload(payloadB64: string, secret: string): string {
  return crypto
    .createHmac("sha256", secret)
    .update(payloadB64)
    .digest("base64url");
}

export function createAdminSessionToken(email: string): string | null {
  const secret = getSessionSecret();
  if (!secret) return null;
  const payload = {
    email,
    role: "admin",
    exp: Math.floor(Date.now() / 1000) + SESSION_MAX_AGE_SEC,
  };
  const payloadB64 = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
  const sig = signPayload(payloadB64, secret);
  return `${payloadB64}.${sig}`;
}

export function verifyAdminSessionToken(
  token: string | undefined
): { email: string; isAdmin: true } | null {
  if (!token) return null;
  const secret = getSessionSecret();
  if (!secret) return null;

  const parts = token.split(".");
  if (parts.length !== 2) return null;
  const [payloadB64, sig] = parts;
  const expectedSig = signPayload(payloadB64, secret);

  const a = Buffer.from(sig);
  const b = Buffer.from(expectedSig);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;

  try {
    const parsed = JSON.parse(
      Buffer.from(payloadB64, "base64url").toString("utf8")
    ) as { email?: string; role?: string; exp?: number };
    if (
      parsed.role === "admin" &&
      typeof parsed.email === "string" &&
      typeof parsed.exp === "number" &&
      parsed.exp > Math.floor(Date.now() / 1000)
    ) {
      return { email: parsed.email, isAdmin: true };
    }
    return null;
  } catch {
    return null;
  }
}

export async function getVerifiedEnvAdminFromCookies(): Promise<{
  email: string;
  isAdmin: true;
} | null> {
  const cookieStore = await cookies();
  const token = cookieStore.get(ADMIN_SESSION_COOKIE)?.value;
  return verifyAdminSessionToken(token);
}

export function adminCookieOptions(secure: boolean) {
  return {
    httpOnly: true,
    sameSite: "lax" as const,
    secure,
    path: "/",
    maxAge: SESSION_MAX_AGE_SEC,
  };
}
