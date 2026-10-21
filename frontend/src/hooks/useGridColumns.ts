import { useEffect, useState } from "react";

export function useGridColumns() {
    const [el, setEl] = useState<HTMLDivElement | null>(null);
    const [columns, setColumns] = useState(2);

    useEffect(() => {
        if (!el) return;

        const observer = new ResizeObserver(([entry]) => {
            const width = entry.contentRect.width;
            if (window.innerWidth < 420) {
                setColumns(2);
            } else {
                setColumns(Math.max(1, Math.floor((width + 4) / 160)));
            }
            
        });

        observer.observe(el);
        return () => observer.disconnect();
    }, [el]);

    return { ref: setEl, columns };
}