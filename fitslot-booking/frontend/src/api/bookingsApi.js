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

export async function fetchTrainers() {
  return parseResponse(await fetch("/api/trainers"));
}

export async function fetchBookings({ status = "", category = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (category) params.set("category", category);
  const query = params.toString();
  return parseResponse(await fetch(`/api/bookings${query ? `?${query}` : ""}`));
}

export async function fetchReport(month) {
  return parseResponse(await fetch("/api/bookings/report?" + new URLSearchParams({ month })));
}

export async function fetchHistory(id) {
  return parseResponse(await fetch(`/api/bookings/${id}/history`));
}

export function createBooking(payload) {
  return postBooking("", payload);
}

export async function postBooking(path, payload) {
  return parseResponse(
    await fetch("/api/bookings" + path, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}
