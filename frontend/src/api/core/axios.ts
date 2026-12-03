import { Constants } from "@/constants";
import { clearAccessToken, getAccessToken } from "@/lib/auth";
import {
  isCredentialEndpoint,
  shouldClearAccessToken,
} from "@/lib/auth-session.mjs";
import Axios, { AxiosError } from "axios";

const axios = Axios.create({
  headers: {
    "X-Requested-With": "XMLHttpRequest",
  },
});

axios.interceptors.request.use(
  (config) => {
    // Browser requests use the same-origin /api rewrite. On the Next server,
    // use the container-to-container address; NEXT_PUBLIC_BACKEND_URL is the
    // browser-facing host address and may point at localhost from this container.
    config.baseURL =
      typeof window === "undefined"
        ? process.env.BACKEND_INTERNAL_URL ||
          process.env.BACKEND_URL ||
          Constants.BACKEND_URL ||
          "http://localhost:8080"
        : "";

    const token = getAccessToken();
    if (token && !isCredentialEndpoint(config.url)) {
      config.headers.Authorization = `Bearer ${token}`;
    } else {
      delete config.headers.Authorization;
    }

    return config;
  },
  (error) => Promise.reject(error),
);

axios.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    if (
      shouldClearAccessToken(
        error.response?.status,
        error.config?.url,
        error.config?.headers?.Authorization,
        getAccessToken(),
      )
    ) {
      clearAccessToken();
    }

    return Promise.reject(error);
  },
);

export { axios };
