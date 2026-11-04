import { useEffect, useState } from "react";

export type Mode = "light" | "dark" | "system";

export const THEMES = [
    { value: "default", label: "Rose" },
    { value: "nature", label: "Nature" },
] as const;

export function useTheme() {
    const [theme, setTheme] = useState(
        () => localStorage.getItem("theme") ?? "default"
    );
    const [mode, setMode] = useState<Mode>(
        () => (localStorage.getItem("mode") as Mode) ?? "system"
    );

    useEffect(() => {
        document.documentElement.dataset.theme = theme;
        localStorage.setItem("theme", theme);
    }, [theme]);

    useEffect(() => {
        const root = document.documentElement;
        const media = window.matchMedia("(prefers-color-scheme: dark)");
        const apply = () =>
            root.classList.toggle(
                "dark",
                mode === "dark" || (mode === "system" && media.matches)
            );

        apply();
        localStorage.setItem("mode", mode);
        media.addEventListener("change", apply);
        return () => media.removeEventListener("change", apply);
    }, [mode]);

    return { theme, setTheme, mode, setMode };
}