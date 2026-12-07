import type { FileType } from "@/types";

/**
 * different catégories: 
 * all 
 * page 
 * 
 * page type
 * 
 * image 
 * 
 * video
 * 
 */

const MA = "MA" as const;
export const mediaAssetsKeys = {
  all: [MA] as const,
  count: () => [MA, "COUNT"] as const,
  lists: () => [MA, "LIST"] as const,
  album: (type?: FileType, albumId?: string) =>
    [MA, "LIST", type ?? "ALL", albumId ?? null] as const,
  details: () => [MA, "DETAIL"] as const,
  detail: (id: string) => [MA, "DETAIL", id] as const,
};