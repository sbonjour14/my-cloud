import { useQuery } from "@tanstack/react-query"
import { getStorageUsed } from "@/lib/http-api/media"
import { mediaAssetsKeys } from "./mediaAsset"

export function useStorageUsage(userId?: string) {
  return useQuery({
    queryKey: mediaAssetsKeys.count(),
    queryFn: getStorageUsed,
    enabled: !!userId
  })
}