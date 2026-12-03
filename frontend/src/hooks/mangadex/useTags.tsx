import useSWR from "swr";
import { Tag } from "@/types/mangadex";

type LocalCategory = {
  id: number;
  name: string;
  slug: string;
  description?: string | null;
};

const API_BASE =
  typeof window !== "undefined"
    ? ""
    : process.env.BACKEND_INTERNAL_URL || "http://localhost:8080";

export default function useTags() {
  const { data, isLoading, error } = useSWR(
    "local-categories",
    async (): Promise<Tag[]> => {
      const response = await fetch(`${API_BASE}/api/categories`, { cache: "no-store" });
      if (!response.ok) throw new Error("Failed to fetch categories");
      const categories = (await response.json()) as LocalCategory[];
      return categories.map((category) => ({
        id: category.slug || String(category.id),
        type: "tag",
        attributes: {
          name: { vi: category.name, en: category.name },
          description: { vi: category.description || "" },
          group: "genre",
          version: 1,
        },
        relationships: [],
      }));
    },
  );

  return { tags: data || [], isLoading, error };
}
