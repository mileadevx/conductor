// Hardened OSS: compatibility-only, no analytics transport.

interface EventParams {
  user_uuid?: string;
  workflow_name?: string;
  user_performed_action?: string;
  error_type?: string;
  event?: object;
  start_time?: number;
  end_time?: number;
  item_id?: string;
}

type SimpleUserInfo = {
  uuid?: string;
  user?: any;
  id?: string;
};

export const GTAG_LABEL = "";
const gtagAbstract = (_event_name: string, _event_params: EventParams) => {};
export const useConfigureGtagUserIdIfPlayground = (_user?: SimpleUserInfo) => {};
// flatten a given nested object
type FlattenedObject = Record<string, any>;

const flattenGtagObject = (
  obj: Record<string, any>,
  prefix = "",
): FlattenedObject => {
  let result: FlattenedObject = {};

  for (const key in obj) {
    const newKey = prefix ? `${prefix}_${key}` : key;

    if (
      typeof obj[key] === "object" &&
      obj[key] !== null &&
      !Array.isArray(obj[key])
    ) {
      const flattenedNestedObject = flattenGtagObject(obj[key], newKey);
      result = { ...result, ...flattenedNestedObject };
    } else if (
      key === "crumbs" &&
      Array.isArray(obj[key]) &&
      obj[key].length > 0
    ) {
      for (let i = 0; i < obj[key].length; i++) {
        const newItem = obj[key][i].ref;
        result[`${newKey}_${obj[key][i].refIdx}`] = newItem;
      }
    } else {
      result[newKey] = obj[key];
    }
  }

  return result;
};

export { gtagAbstract, flattenGtagObject };
