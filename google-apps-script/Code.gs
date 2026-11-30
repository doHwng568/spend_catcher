/**
 * SpendCatcher - Google Apps Script Web App
 * Nhận dữ liệu JSON từ app Android và ghi/cập nhật vào Google Sheet.
 *
 * HƯỚNG DẪN NHANH:
 * 1. Đổi giá trị SECRET_TOKEN bên dưới thành một chuỗi bí mật của riêng bạn.
 * 2. Lưu lại (Ctrl+S), bấm Deploy -> New deployment -> Web app.
 * 3. Execute as: Me | Who has access: Anyone -> Deploy và copy Web App URL.
 */
const SECRET_TOKEN = "DOI_TOKEN_BI_MAT_CUA_BAN_O_DAY";
const SHEET_NAME = "GiaoDich";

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
    let sheet = ss.getSheetByName(SHEET_NAME);
    if (!sheet) {
      sheet = ss.insertSheet(SHEET_NAME);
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
          return jsonResponse({ ok: true, action: "updated", id: body.id });
        }
      }
    }

    sheet.appendRow(rowValues);
    return jsonResponse({ ok: true, action: "inserted", id: body.id });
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
