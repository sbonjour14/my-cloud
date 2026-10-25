export const albumKeys = {
    all: ["albums"] as const,
    root: ["albums", "root"] as const,
    album: (id?: string) => id ? (["albums", id]   as const): albumKeys.root
};