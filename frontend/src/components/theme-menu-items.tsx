// src/components/ThemeMenuItems.tsx
import { MonitorIcon, MoonIcon, PaletteIcon, SunIcon } from "lucide-react";
import {
    DropdownMenuRadioGroup,
    DropdownMenuRadioItem,
    DropdownMenuSeparator,
    DropdownMenuSub,
    DropdownMenuSubContent,
    DropdownMenuSubTrigger,
} from "@/components/ui/dropdown-menu";
import { THEMES, useTheme, type Mode } from "@/stores/ThemeStore";

export function ThemeMenuItems() {
    const { theme, setTheme, mode, setMode } = useTheme();

    return (
        <DropdownMenuSub>
            <DropdownMenuSubTrigger className="cursor-pointer">
                <PaletteIcon />
                Apparence
            </DropdownMenuSubTrigger>

            <DropdownMenuSubContent>
                <DropdownMenuRadioGroup
                    value={theme}
                    onValueChange={v => v && setTheme(v)}
                >
                    {THEMES.map(t => (
                        <DropdownMenuRadioItem
                            key={t.value}
                            value={t.value}
                            className="cursor-pointer"
                        >
                            {t.label}
                        </DropdownMenuRadioItem>
                    ))}
                </DropdownMenuRadioGroup>

                <DropdownMenuSeparator />

                <DropdownMenuRadioGroup
                    value={mode}
                    onValueChange={v => v && setMode(v as Mode)}
                >
                    <DropdownMenuRadioItem value="system" className="cursor-pointer">
                        <MonitorIcon />
                        System
                    </DropdownMenuRadioItem>
                    <DropdownMenuRadioItem value="light" className="cursor-pointer">
                        <SunIcon />
                        Light
                    </DropdownMenuRadioItem>
                    <DropdownMenuRadioItem value="dark" className="cursor-pointer">
                        <MoonIcon />
                        Dark
                    </DropdownMenuRadioItem>
                </DropdownMenuRadioGroup>
            </DropdownMenuSubContent>
        </DropdownMenuSub>
    );
}