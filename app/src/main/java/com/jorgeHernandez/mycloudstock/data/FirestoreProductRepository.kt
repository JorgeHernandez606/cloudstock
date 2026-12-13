package com.jorgeHernandez.mycloudstock.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.jorgeHernandez.mycloudstock.data.model.Category
import com.jorgeHernandez.mycloudstock.data.model.Product
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreProductRepository(
    private val db: FirebaseFirestore = Firebase.firestore,
    private val auth: FirebaseAuth = Firebase.auth
) : ProductRepository {

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User not signed in")

    override fun observeMyProducts(): Flow<List<Product>> = callbackFlow {
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            close(e)
            return@callbackFlow
        }

        val registration = db.collection("products")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val products = snapshot.documents.mapNotNull { doc ->
                        Product(
                            productId = doc.id,
                            userId = doc.getString("userId") ?: "",
                            name = doc.getString("name") ?: "",
                            categoryId = doc.getString("categoryId") ?: "",
                            categoryName = doc.getString("categoryName") ?: "",
                            stock = (doc.getLong("stock") ?: 0L).toInt(),
                            maxCapacity = (doc.getLong("maxCapacity") ?: 0L).toInt(),
                            status = doc.getString("status") ?: "pending",
                            rejectReason = doc.getString("rejectReason"),
                            createdAt = doc.getTimestamp("createdAt"),
                            updatedAt = doc.getTimestamp("updatedAt")
                        )
                    }
                    trySend(products)
                }
            }

        awaitClose { registration.remove() }
    }

    override suspend fun getProduct(id: String): Result<Product> = runCatching {
        val doc = db.collection("products").document(id).get().await()
        if (!doc.exists()) throw NoSuchElementException("Product not found")
        Product(
            productId = doc.id,
            userId = doc.getString("userId") ?: "",
            name = doc.getString("name") ?: "",
            categoryId = doc.getString("categoryId") ?: "",
            categoryName = doc.getString("categoryName") ?: "",
            stock = (doc.getLong("stock") ?: 0L).toInt(),
            maxCapacity = (doc.getLong("maxCapacity") ?: 0L).toInt(),
            status = doc.getString("status") ?: "pending",
            rejectReason = doc.getString("rejectReason"),
            createdAt = doc.getTimestamp("createdAt"),
            updatedAt = doc.getTimestamp("updatedAt")
        )
    }

    override suspend fun getCategories(): Result<List<Category>> = runCatching {
        val snapshot = db.collection("categories").get().await()
        snapshot.toObjects(Category::class.java).sortedBy { it.id }
    }

    override suspend fun addProduct(input: ProductInput): Result<String> = runCatching {
        val uid = requireUid()
        val data = hashMapOf(
            "userId" to uid,
            "name" to input.name.trim(),
            "categoryId" to input.categoryId,
            "categoryName" to input.categoryName,
            "stock" to input.stock,
            "maxCapacity" to input.maxCapacity,
            "status" to "pending",
            "rejectReason" to null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val docRef = db.collection("products").add(data).await()
        docRef.id
    }

    override suspend fun updateProduct(id: String, input: ProductInput): Result<Unit> = runCatching {
        val docSnapshot = db.collection("products").document(id).get().await()
        val oldName = docSnapshot.getString("name") ?: ""
        val oldCategoryId = docSnapshot.getString("categoryId") ?: ""

        val updates = mutableMapOf<String, Any?>(
            "name" to input.name.trim(),
            "categoryId" to input.categoryId,
            "categoryName" to input.categoryName,
            "stock" to input.stock,
            "maxCapacity" to input.maxCapacity,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val ruleFieldsChanged =
            oldName.trim().lowercase() != input.name.trim().lowercase() ||
                oldCategoryId != input.categoryId

        if (ruleFieldsChanged) {
            updates["status"] = "pending"
            updates["rejectReason"] = FieldValue.delete()
        }

        db.collection("products").document(id).update(updates).await()
    }

    override suspend fun updateProduct(oldProduct: Product, updatedProduct: Product): Result<Unit> = runCatching {
        val updates = mutableMapOf<String, Any?>(
            "name" to updatedProduct.name.trim(),
            "categoryId" to updatedProduct.categoryId,
            "categoryName" to updatedProduct.categoryName,
            "stock" to updatedProduct.stock,
            "maxCapacity" to updatedProduct.maxCapacity,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val ruleFieldsChanged =
            oldProduct.name.trim().lowercase() != updatedProduct.name.trim().lowercase() ||
                oldProduct.categoryId != updatedProduct.categoryId

        if (ruleFieldsChanged) {
            updates["status"] = "pending"
            updates["rejectReason"] = FieldValue.delete()
        }

        db.collection("products")
            .document(updatedProduct.productId)
            .update(updates)
            .await()
    }

    override suspend fun deleteProduct(id: String): Result<Unit> = runCatching {
        db.collection("products").document(id).delete().await()
    }
}
