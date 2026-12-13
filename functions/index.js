const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();
const db = getFirestore();

const MAX_ACTIVE_PRODUCTS_PER_USER = 5;

exports.validateProduct = onDocumentWritten("products/{productId}", async (event) => {
  const after = event.data?.after;
  if (!after || !after.exists) {
    return;
  }

  const productId = event.params.productId;
  const data = after.data();
  if (!data) return;

  if (data.status !== "pending") {
    return;
  }

  const userId = String(data.userId ?? "");
  const normalizedName = String(data.name ?? "").trim().toLowerCase();
  const categoryId = String(data.categoryId ?? "");
  const currentCreatedMillis = data.createdAt?.toMillis?.() ?? 0;

  const snapshot = await db
    .collection("products")
    .where("userId", "==", userId)
    .where("status", "in", ["pending", "confirmed"])
    .get();

  const earlierActiveDocs = snapshot.docs.filter((doc) => {
    if (doc.id === productId) return false;
    const other = doc.data();
    if (other.status === "confirmed") return true;

    const otherCreatedMillis = other.createdAt?.toMillis?.() ?? 0;
    if (otherCreatedMillis !== currentCreatedMillis) {
      return otherCreatedMillis < currentCreatedMillis;
    }
    return doc.id < productId;
  });

  const hasDuplicateInCategory = earlierActiveDocs.some((doc) => {
    const other = doc.data();
    const otherName = String(other.name ?? "").trim().toLowerCase();
    const otherCategory = String(other.categoryId ?? "");
    return otherName === normalizedName && otherCategory === categoryId;
  });

  if (hasDuplicateInCategory) {
    const reason = "Duplicate active product name in the same category.";
    await after.ref.update({
      status: "rejected",
      rejectReason: reason,
      updatedAt: FieldValue.serverTimestamp(),
    });
    logger.info(`Product ${productId} REJECTED: ${reason}`);
    return;
  }


  if (earlierActiveDocs.length >= MAX_ACTIVE_PRODUCTS_PER_USER) {
    const reason = `Maximum active products limit (${MAX_ACTIVE_PRODUCTS_PER_USER}) reached.`;
    await after.ref.update({
      status: "rejected",
      rejectReason: reason,
      updatedAt: FieldValue.serverTimestamp(),
    });
    logger.info(`Product ${productId} REJECTED: ${reason}`);
    return;
  }

  await after.ref.update({
    status: "confirmed",
    rejectReason: FieldValue.delete(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  logger.info(`Product ${productId} CONFIRMED.`);
});
