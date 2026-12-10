import type { CSSProperties } from "react";

export const INK = "#292B2F";
export const MUTED = "#6F6B64";
export const LINE = "#D8CFC0";

export const labelStyle: CSSProperties = {
  display: "block",
  fontSize: 14,
  color: MUTED,
  margin: "0 0 6px",
};

export const fieldStyle: CSSProperties = {
  width: "100%",
  padding: "8px 0",
  border: 0,
  borderBottom: `1px solid ${LINE}`,
  background: "transparent",
  color: INK,
  fontSize: 15,
  fontFamily: "inherit",
  outline: "none",
  borderRadius: 0,
};

export const groupStyle: CSSProperties = { margin: "0 0 20px" };

export const linkButton: CSSProperties = {
  padding: 0,
  border: 0,
  background: "none",
  color: INK,
  fontSize: 14,
  textDecoration: "underline",
  textUnderlineOffset: 3,
  cursor: "pointer",
};

export const solidButton: CSSProperties = {
  padding: "10px 16px",
  border: 0,
  background: INK,
  color: "#FAF9F6",
  fontSize: 14,
  cursor: "pointer",
};
