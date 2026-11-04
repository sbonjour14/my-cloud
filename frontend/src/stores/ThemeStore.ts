import {create} from "zustand"
import {persist} from "zustand/middleware"


export type Mode = "light" | "dark" | "system";

export const THEMES = [
    { value: "default", label: "Rose" },
    { value: "nature", label: "Nature" },
    { value: "matcha", label: "Matcha" },
] as const;


interface ThemeState {
  theme: string
  mode: Mode
  setTheme: (theme: string) => void
  setMode: (mode: Mode) => void
}

export const useTheme = create<ThemeState>()(
    persist(
        (set) => ({
            theme: "default",
            mode: "system",
            setTheme: (theme) => set( {theme}),
            setMode: (mode) => set({mode})
    }),
    {name: "theme-storage"})
);

const media = window.matchMedia("(prefers-color-scheme: dark)");

function apply() {
  const { theme, mode } = useTheme.getState();
  const root = document.documentElement;
  root.dataset.theme = theme;
  root.classList.toggle(
    "dark",
    mode === "dark" || (mode === "system" && media.matches)
  );
}

apply();
useTheme.subscribe(apply);
media.addEventListener("change", apply);