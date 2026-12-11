import { label } from "../utils/format.js";

// tone: "" (teal) | "closed" (grey) | "bad" (red)
export default function Pill({ children, tone = "" }) {
  return <span className={`pill ${tone}`}>{typeof children === "string" ? label(children) : children}</span>;
}
