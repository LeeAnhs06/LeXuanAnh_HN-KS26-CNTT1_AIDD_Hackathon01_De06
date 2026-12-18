import { useEffect, useState } from "react";
import {
  createBooking,
  extendBooking,
  fetchBookingDetail,
  fetchBookings,
  fetchCars,
  fetchHealth,
  fetchMonthlyReport,
  pickUpBooking,
  returnBooking,
} from "./api/bookingsApi";

const INITIAL_FORM = {
  carId: "1",
  customerName: "",
  startDate: "2026-12-28",
  endDate: "2026-12-29",
};

const STATUS_LABELS = {
  BOOKED: "Đã đặt",
  ON_TRIP: "Đang thuê",
  RETURNED: "Đã trả xe",
  CANCELLED: "Đã huỷ",
};

const PAGE_SIZE = 5;

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [cars, setCars] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 1, totalPages: 0, totalItems: 0 });
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", carType: "", page: 1 });
  const [banner, setBanner] = useState(null);
  const [extensionInputs, setExtensionInputs] = useState({});
  const [selectedHistory, setSelectedHistory] = useState(null);
  const [returnInputs, setReturnInputs] = useState({});
  const [reportMonth, setReportMonth] = useState("2026-12");
  const [reportData, setReportData] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, listData] = await Promise.all([
        fetchHealth(),
        fetchBookings({ ...nextFilters, size: PAGE_SIZE }),
      ]);
      setToday(healthData.today);
      setBookings(listData.bookings);
      setPageInfo({ page: listData.page, totalPages: listData.totalPages, totalItems: listData.totalItems });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchCars()
      .then((data) => setCars(data.cars))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createBooking({ ...form, carId: Number(form.carId) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.booking.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handlePickup(booking) {
    try {
      const data = await pickUpBooking(booking.id);
      setBanner({ type: "ok", text: `Đã giao xe đơn #${data.booking.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleExtend(booking) {
    const rawDays = extensionInputs[booking.id];
    const extraDays = rawDays === undefined || rawDays === "" ? undefined : Number(rawDays);
    try {
      const data = await extendBooking(booking.id, extraDays);
      setBanner({
        type: "ok",
        text: `Đã gia hạn đơn #${data.booking.id} thêm ${extraDays} ngày, phí lần này ${money(data.fee)}`,
      });
      setSelectedHistory({ booking: data.booking, history: data.history || [] });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(booking) {
    try {
      const data = await fetchBookingDetail(booking.id);
      setSelectedHistory({ booking: data.booking, history: data.history || [] });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleReturn(booking) {
    const input = returnInputs[booking.id] || {};
    const kmDriven = input.kmDriven === undefined || input.kmDriven === "" ? undefined : Number(input.kmDriven);
    const returnTime = input.returnTime ? input.returnTime : undefined;
    try {
      const data = await returnBooking(booking.id, { kmDriven, returnTime });
      setBanner({
        type: "ok",
        text: `Đã trả xe đơn #${data.booking.id}, tổng tiền ${money(data.booking.totalAmount)}`,
      });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleLoadReport(event) {
    event.preventDefault();
    try {
      const data = await fetchMonthlyReport(reportMonth);
      setReportData(data);
    } catch (err) {
      setReportData(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value, page: 1 };
    setFilters(next);
    refreshList(next);
  }

  function goToPage(page) {
    const next = { ...filters, page };
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <header className="app-header">
        <div className="brand">
          <div className="brand-logo">CG</div>
          <div>
            <h1>CarGo</h1>
            <p className="subtitle">Quản lý thuê xe tự lái</p>
          </div>
        </div>
        <div className="meta-pill">
          Ngày hệ thống: <strong>{today}</strong>
        </div>
      </header>

      {banner && (
        <div className={`banner ${banner.type}`}>
          <span>{banner.text}</span>
          <button
            type="button"
            className="banner-close"
            aria-label="Đóng thông báo"
            onClick={() => setBanner(null)}
          >
            ×
          </button>
        </div>
      )}

      <div className="card">
        <h2>Tạo đơn thuê xe</h2>
        <form className="form-grid" onSubmit={handleCreate}>
          <div className="field">
            <label htmlFor="carId">Chọn xe</label>
            <select id="carId" value={form.carId} onChange={(e) => setForm({ ...form, carId: e.target.value })}>
              {cars.map((car) => (
                <option key={car.id} value={car.id}>
                  {car.name} - {car.carType} ({money(car.dailyRate)}/ngày)
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="customerName">Tên khách hàng</label>
            <input
              id="customerName"
              placeholder="Nhập tên khách"
              value={form.customerName}
              onChange={(e) => setForm({ ...form, customerName: e.target.value })}
            />
          </div>
          <div className="field">
            <label htmlFor="startDate">Từ ngày</label>
            <input
              id="startDate"
              type="date"
              value={form.startDate}
              onChange={(e) => setForm({ ...form, startDate: e.target.value })}
            />
          </div>
          <div className="field">
            <label htmlFor="endDate">Đến ngày</label>
            <input
              id="endDate"
              type="date"
              value={form.endDate}
              onChange={(e) => setForm({ ...form, endDate: e.target.value })}
            />
          </div>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="card-header">
          <h2>Danh sách đơn thuê</h2>
          <div className="filter-row">
            <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
              <option value="">Tất cả trạng thái</option>
              {Object.entries(STATUS_LABELS).map(([value, label]) => (
                <option key={value} value={value}>{label}</option>
              ))}
            </select>
            <select value={filters.carType} onChange={(e) => changeFilter("carType", e.target.value)}>
              <option value="">Tất cả loại xe</option>
              <option value="SEDAN">SEDAN</option>
              <option value="SUV">SUV</option>
              <option value="MPV">MPV</option>
            </select>
          </div>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th><th>Xe</th><th>Khách</th><th>Thời gian</th><th>Tiền thuê + gia hạn</th><th>Trạng thái</th><th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {bookings.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty-state">Không có đơn thuê nào phù hợp.</td>
                </tr>
              ) : (
                bookings.map((booking) => (
                  <tr key={booking.id}>
                    <td>#{booking.id}</td>
                    <td>
                      <span className="car-name">{booking.car?.name}</span>
                      {booking.car?.carType && <span className="car-type">{booking.car.carType}</span>}
                    </td>
                    <td>{booking.customerName}</td>
                    <td>{booking.startDate} → {booking.endDate}</td>
                    <td>{money(booking.rentalFee + booking.extensionFee)}</td>
                    <td>
                      <span className={`badge badge-${booking.status}`}>
                        {STATUS_LABELS[booking.status] || booking.status}
                      </span>
                      {booking.status === "RETURNED" && (
                        <div className="sub-amount">Tổng {money(booking.totalAmount)}</div>
                      )}
                    </td>
                    <td>
                      <div className="action-cell">
                        {booking.status === "BOOKED" && (
                          <button type="button" onClick={() => handlePickup(booking)}>Giao xe</button>
                        )}
                        {(booking.status === "BOOKED" || booking.status === "ON_TRIP") && (
                          <>
                            <input
                              type="number"
                              min="1"
                              max="10"
                              step="1"
                              placeholder="Ngày thêm"
                              value={extensionInputs[booking.id] || ""}
                              onChange={(e) =>
                                setExtensionInputs({ ...extensionInputs, [booking.id]: e.target.value })
                              }
                            />
                            <button type="button" className="secondary" onClick={() => handleExtend(booking)}>
                              Gia hạn
                            </button>
                          </>
                        )}
                        {booking.status === "ON_TRIP" && (
                          <>
                            <input
                              type="number"
                              min="0"
                              step="1"
                              placeholder="Km đã chạy"
                              value={returnInputs[booking.id]?.kmDriven || ""}
                              onChange={(e) =>
                                setReturnInputs({
                                  ...returnInputs,
                                  [booking.id]: { ...(returnInputs[booking.id] || {}), kmDriven: e.target.value },
                                })
                              }
                            />
                            <input
                              type="time"
                              value={returnInputs[booking.id]?.returnTime || ""}
                              onChange={(e) =>
                                setReturnInputs({
                                  ...returnInputs,
                                  [booking.id]: { ...(returnInputs[booking.id] || {}), returnTime: e.target.value },
                                })
                              }
                            />
                            <button type="button" onClick={() => handleReturn(booking)}>
                              Trả xe
                            </button>
                          </>
                        )}
                        <button type="button" className="secondary" onClick={() => handleViewHistory(booking)}>
                          Lịch sử
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <div className="pager">
          <span>
            Trang <strong>{pageInfo.page}</strong> / {pageInfo.totalPages} · {pageInfo.totalItems} đơn
          </span>
          <div className="pager-actions">
            <button type="button" className="secondary" disabled={pageInfo.page <= 1} onClick={() => goToPage(pageInfo.page - 1)}>
              Trang trước
            </button>
            <button type="button" className="secondary" disabled={pageInfo.page >= pageInfo.totalPages} onClick={() => goToPage(pageInfo.page + 1)}>
              Trang sau
            </button>
          </div>
        </div>
      </div>

      {selectedHistory && (
        <div className="card">
          <div className="card-header">
            <h2>Lịch sử gia hạn của đơn #{selectedHistory.booking.id}</h2>
            <button type="button" className="ghost" onClick={() => setSelectedHistory(null)}>
              Đóng
            </button>
          </div>
          {selectedHistory.history.length === 0 ? (
            <p className="empty-state">Chưa có lần gia hạn nào được lưu.</p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Ngày kết thúc cũ</th><th>Ngày kết thúc mới</th><th>Số ngày thêm</th><th>Phí</th><th>Ngày gia hạn</th>
                  </tr>
                </thead>
                <tbody>
                  {selectedHistory.history.map((item) => (
                    <tr key={item.id}>
                      <td>{item.oldEndDate}</td>
                      <td>{item.newEndDate}</td>
                      <td>{item.addedDays}</td>
                      <td>{money(item.fee)}</td>
                      <td>{item.createdAt}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <h2>Báo cáo tháng</h2>
          <form className="filter-row" onSubmit={handleLoadReport}>
            <input type="month" value={reportMonth} onChange={(e) => setReportMonth(e.target.value)} required />
            <button type="submit">Xem báo cáo</button>
          </form>
        </div>
        {reportData && (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Loại xe</th><th>Số đơn đã trả</th><th>Doanh thu</th>
                  </tr>
                </thead>
                <tbody>
                  {Object.entries(reportData.byCarType).map(([carType, values]) => (
                    <tr key={carType}>
                      <td><span className="car-type">{carType}</span></td>
                      <td>{values.returnedCount}</td>
                      <td>{money(values.revenue)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="report-summary">
              <div className="stat-box">
                <div className="stat-label">Tháng {reportData.month} · Tổng đơn đã trả</div>
                <div className="stat-value">{reportData.totalReturnedCount} đơn</div>
              </div>
              <div className="stat-box">
                <div className="stat-label">Tổng doanh thu</div>
                <div className="stat-value">{money(reportData.totalRevenue)}</div>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
