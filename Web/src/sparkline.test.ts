import { describe, expect, it } from "vitest";
import { rangeLabel } from "./sparkline";

describe("rangeLabel", () => {
  it("shows the lowest, average and highest value", () => {
    expect(rangeLabel([1, 2, 6])).toBe("↓ 1.00   ~ 3.00   ↑ 6.00");
  });
});
