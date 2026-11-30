/**
 * SpendCatcher - Google Apps Script Web App
 * Nhận dữ liệu JSON từ app Android và tự động ghi vào tab theo từng tháng (vd: 2026-11).
 * Khi sang tháng mới, script tự động tạo tab mới kèm hàng tiêu đề.
 *
 * HƯỚNG DẪN CẬP NHẬT:
 * 1. Giữ nguyên SECRET_TOKEN của bạn bên dưới.
 * 2. Lưu (Ctrl+S) -> Deploy -> Manage deployments -> bấm biểu tượng bút chì (Edit)
 *    -> Version: chọn "New version" -> bấm Deploy (URL cũ vẫn giữ nguyên).
 */
const SECRET_TOKEN = "DOI_TOKEN_BI_MAT_CUA_BAN_O_DAY";

const HEADERS = [
  "ID giao dịch",
  "Ngày giờ",
  "Nguồn",
  "Loại",
  "Số tiền",
  "Số dư sau GD",
  "Danh mục",
  "Ghi chú",
  "Nội dung gốc"
];

function resolveMonthlySheetName(dateTimeStr, ss) {
  // Định dạng từ app: "dd/MM/yyyy HH:mm:ss" -> trích xuất thành "yyyy-MM"
  if (dateTimeStr) {
    const match = String(dateTimeStr).match(/(\d{2})\/(\d{2})\/(\d{4})/);
    if (match) {
      const month = match[2];
      const year = match[3];
      return year + "-" + month;
    }
  }
  return Utilities.formatDate(new Date(), ss.getSpreadsheetTimeZone(), "yyyy-MM");
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(10000);
    const body = JSON.parse(e.postData.contents || "{}");

    if (!body.token || body.token !== SECRET_TOKEN) {
      return jsonResponse({ ok: false, error: "Sai secret token" });
    }

    if (!body.id) {
      return jsonResponse({ ok: false, error: "Thiếu ID giao dịch" });
    }

    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheetName = resolveMonthlySheetName(body.dateTime, ss);
    let sheet = ss.getSheetByName(sheetName);
    if (!sheet) {
      sheet = ss.insertSheet(sheetName);
    }

    if (sheet.getLastRow() === 0) {
      sheet.appendRow(HEADERS);
      sheet.getRange(1, 1, 1, HEADERS.length).setFontWeight("bold");
      sheet.setFrozenRows(1);
    }

    const rowValues = [
      String(body.id),
      body.dateTime || "",
      body.source || "",
      body.type || "",
      Number(body.amount || 0),
      body.balanceAfter !== null && body.balanceAfter !== undefined && body.balanceAfter !== ""
        ? Number(body.balanceAfter)
        : "",
      body.category || "Chờ phân loại",
      body.note || "",
      body.rawContent || ""
    ];

    const lastRow = sheet.getLastRow();
    if (lastRow > 1) {
      const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
      for (let i = 0; i < ids.length; i++) {
        if (String(ids[i][0]) === String(body.id)) {
          sheet.getRange(i + 2, 1, 1, rowValues.length).setValues([rowValues]);
          return jsonResponse({ ok: true, action: "updated", sheet: sheetName, id: body.id });
        }
      }
    }

    sheet.appendRow(rowValues);
    return jsonResponse({ ok: true, action: "inserted", sheet: sheetName, id: body.id });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err) });
  } finally {
    lock.releaseLock();
  }
}

function doGet() {
  return jsonResponse({ ok: true, service: "SpendCatcher Web App" });
}

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
