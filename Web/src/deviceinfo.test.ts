import { describe, expect, it } from "vitest";
import { minutesLeft } from "./deviceinfo";

describe("minutesLeft", () => {
  it("shows whole minutes and hides a full or unknown battery", () => {
    expect(minutesLeft(5400)).toBe("90 min");
    expect(minutesLeft(0)).toBe("—");
    expect(minutesLeft(Infinity)).toBe("—");
  });
});
