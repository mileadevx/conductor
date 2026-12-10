// Hardened OSS: legacy analytics plugin interfaces are inert.
export type Trackers = "gtag" | "gtm" | "segment";
export type AutoAttributeSettings = {
  uuidCookieName?: string; uuidKey?: string; uuid?: string; uuidAutoPersist?: boolean;
};
export const autoAttributesPlugin = (_settings: AutoAttributeSettings = {}) => (_client: unknown) => {};
export const thirdPartyTrackingPlugin = (_settings: unknown = {}) => (_client: unknown) => {};
