import { useEffect, useRef, useState } from "react";

export function useGridColumns() {
    const ref = useRef<HTMLDivElement>(null);
    const [columns, setColumns] = useState(2);

    useEffect(() => {
        const el = ref.current;
        if (!el) return;

        const observer = new ResizeObserver(([entry]) => {
            const width = entry.contentRect.width;
            if (window.innerWidth < 640) {
                setColumns(2);
            } else {
                setColumns(Math.max(1, Math.floor((width + 4) / 154)));
            }
        });

        observer.observe(el);
        return () => observer.disconnect();
    }, []);

    return { ref, columns };
}