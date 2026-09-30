import useSWR from "swr/immutable";
import { MangadexApi } from "@/api";
import { useSettingsContext } from "@/contexts/settings";
import { verifyChapterSessionWithVM } from "@/lib/api";

export default function useChapterPages(chapterId: string | null) {
  const { dataSaver } = useSettingsContext();

  const isNumericChapter = chapterId && /^\d+$/.test(chapterId);

  const { data, isLoading, error } = useSWR(
    chapterId ? ["chapter-pages", chapterId] : null,
    async () => {
      // 1. If numeric chapter from Truyen24h secure system: perform VM Handshake!
      if (isNumericChapter) {
        try {
          const session = await verifyChapterSessionWithVM(chapterId!);
          return {
            type: "TRUYEN24H_VM_SESSION",
            session,
            pages: session.pages?.map((p) => p.scrambledImageUrl) || [],
          };
        } catch (vmErr) {
          console.error("VM Verification failed:", vmErr);
          throw vmErr;
        }
      }

      // 2. Otherwise fetch from MangaDex
      return MangadexApi.AtHome.getAtHomeServerChapterId(chapterId!, {
        forcePort443: false,
      });
    }
  );

  let pages: string[] = [];

  if (data) {
    if ((data as any).type === "TRUYEN24H_VM_SESSION") {
      pages = (data as any).pages || [];
    } else {
      const respData = (data as any)?.data as MangadexApi.AtHome.GetAtHomeServerChapterIdResponse;
      const successData = respData?.chapter;
      pages = successData
        ? dataSaver
          ? successData.dataSaver.map(
              (originalData) =>
                `${respData.baseUrl}/data-saver/${successData.hash}/${originalData}`
            )
          : successData.data.map(
              (originalData) =>
                `${respData.baseUrl}/data/${successData.hash}/${originalData}`
            )
        : [];
    }
  }

  return { pages, isLoading, error, sessionData: (data as any)?.session };
}
