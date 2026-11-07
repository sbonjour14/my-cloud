import { create } from "zustand"

export interface SelectionStore {
    isSelectionMode: boolean
    setSelectionMode: (open: boolean) => void

    selected: Set<string>

    visibleIds: string[]
    setVisibleIds: (newIds:string[]) => void

    toggle: (id: string) => void
    toggleAll: () => void

    close: () => void
}


export const useSelect = create<SelectionStore>()((set, get) => {
    const has = (id: string) => get().selected.has(id);
    const add = (id: string) =>
        set(state => ({ selected: new Set(state.selected).add(id) }));

    const remove = (id: string) =>
        set(state => {
            const next = new Set(state.selected);
            next.delete(id);
            return { selected: next };
        });

    const isFull = () => {
        const state = get();
        return  state.visibleIds.length > 0 && state.selected.size === state.visibleIds.length;
    }



    return ({
        isSelectionMode: false,
        setSelectionMode: (open) => set({isSelectionMode: open}),

        selected: new Set(),

        visibleIds: [],
        setVisibleIds: (newIds) => set({visibleIds: newIds}),

        toggleAll: () => isFull() ? set({selected:  new Set()}) : set(state => ({selected: new Set(state.visibleIds)})),
        toggle: (id) => has(id) ? remove(id) : add(id),

        close: () => set({selected: new Set(), isSelectionMode: false})
    });
})