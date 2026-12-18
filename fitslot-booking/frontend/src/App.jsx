import { useEffect, useRef, useState } from "react";
import { createBooking, fetchBookings, fetchHealth, fetchTrainers, postBooking, fetchHistory } from "./api/bookingsApi";

const INITIAL_FORM = {
  trainerId: "",
  memberName: "",
  sessionDate: "",
  startTime: "09:00",
};

const STATUS_LABELS = {
  BOOKED: "Đã đặt",
  CHECKED_IN: "Đã đến tập",
  CANCELLED: "Đã huỷ",
};

const CATEGORY_LABELS = {
  YOGA: "Yoga",
  BOXING: "Boxing",
  FITNESS: "Thể hình",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [trainers, setTrainers] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", category: "" });
  const [banner, setBanner] = useState(null);

  const [panel, setPanel] = useState(null);
  const requestId = useRef(0);
  const [busy, setBusy] = useState(false);

  async function refreshList(nextFilters = filters) {
    const current = ++requestId.current;
    try {
      const [healthData, bookingsData] = await Promise.all([fetchHealth(), fetchBookings(nextFilters)]);
      if (current !== requestId.current) return;
      setToday(healthData.today);
      setForm(prev => ({ ...prev, sessionDate: prev.sessionDate || healthData.today }));
      setBookings(bookingsData.bookings);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchTrainers()
      .then(({ trainers }) => {
        setTrainers(trainers);
        setForm(prev => ({ ...prev, trainerId: prev.trainerId || trainers[0]?.id || "" }));
      })
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createBooking({ ...form, trainerId: Number(form.trainerId) });
      setBanner({ type: "ok", text: `Đã đặt buổi #${data.booking.id}` });
      setForm({ ...form, memberName: "" });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function perform(booking, action, payload) {
    setBusy(true);
    try {
      const data = await postBooking(`/${booking.id}/${action}`, payload);
      setPanel(null);
      const message = action === "reschedule" ? `Đã đổi lịch #${booking.id} · Phí ${money(data.fee)}` : `#${booking.id} · ${STATUS_LABELS[data.booking.status]}`;
      setBanner({ type: "ok", text: message });
      await refreshList();
    } catch (err) {
      if (panel) setPanel({ ...panel, error: err.message });
      else setBanner({ type: "err", text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function showHistory(booking) {
    setBusy(true);
    try {
      const { history } = await fetchHistory(booking.id);
      setPanel({ booking, history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setBusy(false);
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <h1>FitSlot</h1>
      <div className="meta">Quản lý đặt buổi tập với huấn luyện viên · Ngày hệ thống: {today}</div>

      {banner && <div role="status" className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Đặt buổi tập</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.trainerId} onChange={(e) => setForm({ ...form, trainerId: e.target.value })}>
            {trainers.map((trainer) => (
              <option key={trainer.id} value={trainer.id}>
                {trainer.name} - {CATEGORY_LABELS[trainer.category]} ({money(trainer.sessionPrice)}, {trainer.sessionMinutes} phút)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên học viên"
            value={form.memberName}
            onChange={(e) => setForm({ ...form, memberName: e.target.value })}
          />
          <span />
          <label>
            Ngày tập <input type="date" value={form.sessionDate} onChange={(e) => setForm({ ...form, sessionDate: e.target.value })} />
          </label>
          <label>
            Giờ bắt đầu <input type="time" step="1800" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} />
          </label>
          <button type="submit">Đặt buổi</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select disabled={busy} aria-label="Loại lớp" value={filters.category} onChange={e => changeFilter("category", e.target.value)}>
            <option value="">Tất cả loại lớp</option>
            {Object.entries(CATEGORY_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <select disabled={busy} aria-label="Trạng thái" value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Huấn luyện viên</th><th>Loại</th><th>Học viên</th><th>Ngày</th><th>Giờ</th><th>Giá buổi</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {bookings.map((booking) => (
              <tr key={booking.id}>
                <td>{booking.id}</td>
                <td>{booking.trainer?.name}</td>
                <td>{CATEGORY_LABELS[booking.trainer?.category]}</td>
                <td>{booking.memberName}</td>
                <td>{booking.sessionDate}</td>
                <td>{booking.startTime} - {booking.endTime}</td>
                <td>{money(booking.price)}</td>
                <td>{STATUS_LABELS[booking.status] || booking.status}</td>
                <td>
                  {booking.status === "BOOKED" && booking.sessionDate === today &&
                    <button disabled={busy} onClick={() => perform(booking, "check-in")}>Check-in</button>}
                  {booking.status === "BOOKED" && booking.sessionDate > today && booking.rescheduleCount < 2 &&
                    <button disabled={busy} onClick={() => setPanel({ booking })}>Đổi lịch</button>}
                  <button className="secondary" disabled={busy} onClick={() => showHistory(booking)}>Lịch sử ({booking.rescheduleCount})</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {panel && <BookingDialog {...panel} busy={busy} close={() => setPanel(null)} perform={perform} />}
    </div>
  );
}

function BookingDialog({ booking, history, busy, close, perform, error }) {
  const dialog = useRef(null);
  useEffect(() => { dialog.current.showModal(); }, []);

  function submit(event) {
    event.preventDefault();
    perform(booking, "reschedule", Object.fromEntries(new FormData(event.currentTarget)));
  }

  return (
    <dialog ref={dialog} onCancel={close} aria-labelledby="dialog-title">
      <h2 id="dialog-title">{history ? "Lịch sử đổi lịch" : "Đổi lịch"} #{booking.id}</h2>
      <p>{booking.memberName} · {booking.sessionDate} · {booking.startTime}</p>
      {error && <p role="alert" className="banner err">{error}</p>}
      {history ? <>
        <p>Đã đổi {booking.rescheduleCount} lần · Tổng phí {money(booking.rescheduleFee)}</p>
        {!history.length && <p>Chưa có bản ghi chi tiết.</p>}
        {history.map(item => <p key={item.id}>
          {item.oldDate} {item.oldStartTime} → {item.newDate} {item.newStartTime}<br />
          Phí {money(item.fee)} · Thực hiện ngày {item.changedDate}
        </p>)}
      </> : <form onSubmit={submit}>
        <label>Ngày mới<input required type="date" name="newDate" defaultValue={booking.sessionDate} /></label>
        <label>Giờ mới<input required type="time" step="1800" name="newStartTime" defaultValue={booking.startTime} /></label>
        <p>Trước 12 giờ thu 10%, từ 12 giờ thu 20%, từ 17 giờ thu 30% giá buổi.</p>
        <button disabled={busy}>Xác nhận đổi lịch</button>
      </form>}
      <button className="secondary" disabled={busy} onClick={close}>Đóng</button>
    </dialog>
  );
}
