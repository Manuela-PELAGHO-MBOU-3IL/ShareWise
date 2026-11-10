// Round avatar with the member's initials.
// Colours are assigned by the member's position in the group (order of joining),
// so members of the same group get different colours (up to 8 members).

const TONES = [
  { bg: "#1f4e3d", fg: "#ffffff" },
  { bg: "#f2b134", fg: "#3a2a05" },
  { bg: "#2f6f9e", fg: "#ffffff" },
  { bg: "#b4536b", fg: "#ffffff" },
  { bg: "#7a4a9e", fg: "#ffffff" },
  { bg: "#1d7f86", fg: "#ffffff" },
  { bg: "#557a5c", fg: "#ffffff" },
  { bg: "#7b5a3c", fg: "#ffffff" },
];

const SIZES = {
  sm: "h-8 w-8 text-xs",
  md: "h-10 w-10 text-sm",
  lg: "h-14 w-14 text-lg",
};

export function initials(name: string): string {
  const parts = name.trim().split(/\s+/);
  const letters = parts.length > 1 ? parts[0][0] + parts[parts.length - 1][0] : name.trim().slice(0, 2);
  return letters.toUpperCase();
}

export function Avatar({ name, index, size = "md" }: { name: string; index: number; size?: keyof typeof SIZES }) {
  const tone = TONES[index % TONES.length];
  return (
    <span
      className={`inline-flex shrink-0 items-center justify-center rounded-full font-bold ring-2 ring-(--sw-canvas) ${SIZES[size]}`}
      style={{ backgroundColor: tone.bg, color: tone.fg }}
      title={name}
      aria-hidden="true"
    >
      {initials(name)}
    </span>
  );
}

export function AvatarStack({ names, size = "sm", max = 5 }: { names: string[]; size?: keyof typeof SIZES; max?: number }) {
  const visible = names.slice(0, max);
  const hidden = names.length - visible.length;
  return (
    <span className="flex -space-x-2.5" aria-label={names.join(", ")}>
      {visible.map((name, index) => (
        <Avatar key={name} name={name} index={index} size={size} />
      ))}
      {hidden > 0 && (
        <span
          className={`inline-flex items-center justify-center rounded-full bg-(--sw-mint) font-bold text-(--sw-forest) ring-2 ring-(--sw-canvas) ${SIZES[size]}`}
        >
          +{hidden}
        </span>
      )}
    </span>
  );
}
