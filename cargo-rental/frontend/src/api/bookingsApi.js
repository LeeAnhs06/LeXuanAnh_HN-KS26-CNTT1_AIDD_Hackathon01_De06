async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchCars() {
  return parseResponse(await fetch("/api/cars"));
}

export async function fetchBookings({ status = "", carType = "", page = 1, size = 10 } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (carType) params.set("carType", carType);
  params.set("page", String(page));
  params.set("size", String(size));
  return parseResponse(await fetch(`/api/bookings?${params.toString()}`));
}

export async function pickUpBooking(id) {
  return parseResponse(await fetch(`/api/bookings/${id}/pickup`, { method: "POST" }));
}

export async function fetchBookingDetail(id) {
  return parseResponse(await fetch(`/api/bookings/${id}`));
}

export async function extendBooking(id, extraDays) {
  return parseResponse(
    await fetch(`/api/bookings/${id}/extend`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ extraDays }),
    })
  );
}

export async function returnBooking(id, payload) {
  return parseResponse(
    await fetch(`/api/bookings/${id}/return`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function fetchMonthlyReport(month) {
  const params = new URLSearchParams({ month });
  return parseResponse(await fetch(`/api/reports/monthly?${params.toString()}`));
}

export async function createBooking(payload) {
  return parseResponse(
    await fetch("/api/bookings", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}
