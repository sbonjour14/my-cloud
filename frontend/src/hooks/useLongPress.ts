import { useCallback, useEffect, useRef } from "react";
import type { PointerEvent, MouseEvent } from "react";

type Options = {
    onLongPress: () => void;
    onClick?: (e: MouseEvent) => void;
    delay?: number;
    moveThreshold?: number;
};

export function useLongPress({ onLongPress, onClick, delay = 500, moveThreshold = 10 }: Options) {
    const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
    const firedRef = useRef(false);
    const startRef = useRef({ x: 0, y: 0 });
    const downRef = useRef(false);

    const cancel = useCallback(() => {
        if (timerRef.current) {
            clearTimeout(timerRef.current);
            timerRef.current = null;
        }
    }, []);

    useEffect(() => cancel, [cancel]);

    const onPointerDown = (e: PointerEvent) => {
        startRef.current = { x: e.clientX, y: e.clientY };
        firedRef.current = false;
        downRef.current = true;
        cancel();
        timerRef.current = setTimeout(() => {
            firedRef.current = true;
            timerRef.current = null;
            onLongPress();
        }, delay);
    };

    const onPointerMove = (e: PointerEvent) => {
        if (!timerRef.current) return;
        const dx = e.clientX - startRef.current.x;
        const dy = e.clientY - startRef.current.y;
        if (Math.hypot(dx, dy) > moveThreshold) cancel();
    };

    const onClickHandler = (e: MouseEvent) => {
        const startedHere = downRef.current;
        downRef.current = false;
        if (!startedHere) return;
        if (firedRef.current) {
            firedRef.current = false;
            e.preventDefault();
            e.stopPropagation();
            return;
        }
        onClick?.(e);
    };

    return {
        onPointerDown,
        onPointerMove,
        onPointerUp: cancel,
        onPointerLeave: cancel,
        onPointerCancel: cancel,
        onClick: onClickHandler,
    };
}