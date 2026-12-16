package com.example.backup

import com.example.data.local.CustomerEntity
import com.example.data.local.DailySalesRecordEntity
import com.example.data.local.FullBackupSnapshot
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.InvoiceLabourEntity
import com.example.data.local.InvoicePartEntity
import com.example.data.local.PaidRecordEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.UdhariRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopProfileEntity
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    private const val BACKUP_FORMAT = "gearup_pro_backup"
    private const val BACKUP_VERSION = 1

    fun serializeSnapshotToJson(snapshot: FullBackupSnapshot): String {
        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("workshopProfile", snapshot.workshopProfile?.let { p ->
                JSONObject().apply {
                    put("id", p.id)
                    put("workshopName", p.workshopName)
                    put("logoPath", p.logoPath)
                    put("ownerName", p.ownerName)
                    put("mobileNumber", p.mobileNumber)
                    put("whatsappNumber", p.whatsappNumber)
                    put("address", p.address)
                    put("city", p.city)
                    put("state", p.state)
                    put("gstNumber", p.gstNumber)
                    put("emailAddress", p.emailAddress)
                    put("updatedAt", p.updatedAt)
                }
            } ?: JSONObject.NULL)

            put("customers", JSONArray().apply {
                snapshot.customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("customerCode", c.customerCode)
                        put("fullName", c.fullName)
                        put("mobileNumber", c.mobileNumber)
                        put("whatsappNumber", c.whatsappNumber)
                        put("address", c.address)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })

            put("vehicles", JSONArray().apply {
                snapshot.vehicles.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("customerId", v.customerId)
                        put("numberPlate", v.numberPlate)
                        put("brand", v.brand)
                        put("model", v.model)
                        put("lastKmReading", v.lastKmReading)
                        put("lastServiceDate", v.lastServiceDate ?: JSONObject.NULL)
                        put("nextServiceReminderDate", v.nextServiceReminderDate ?: JSONObject.NULL)
                        put("updatedAt", v.updatedAt)
                    })
                }
            })

            put("invoices", JSONArray().apply {
                snapshot.invoices.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("invoiceNumber", i.invoiceNumber)
                        put("invoiceDate", i.invoiceDate)
                        put("customerId", i.customerId)
                        put("vehicleId", i.vehicleId)
                        put("customerCode", i.customerCode)
                        put("customerName", i.customerName)
                        put("customerMobile", i.customerMobile)
                        put("customerWhatsapp", i.customerWhatsapp)
                        put("customerAddress", i.customerAddress)
                        put("bikeBrand", i.bikeBrand)
                        put("bikeModel", i.bikeModel)
                        put("vehicleNumberPlate", i.vehicleNumberPlate)
                        put("kmReading", i.kmReading)
                        put("serviceDate", i.serviceDate)
                        put("nextServiceReminderDate", i.nextServiceReminderDate ?: JSONObject.NULL)
                        put("partsTotalPaise", i.partsTotalPaise)
                        put("labourTotalPaise", i.labourTotalPaise)
                        put("subtotalPaise", i.subtotalPaise)
                        put("discountPaise", i.discountPaise)
                        put("grandTotalPaise", i.grandTotalPaise)
                        put("paidAmountPaise", i.paidAmountPaise)
                        put("remainingDuePaise", i.remainingDuePaise)
                        put("paymentStatus", i.paymentStatus.name)
                        put("notes", i.notes)
                        put("pdfFilePath", i.pdfFilePath)
                        put("pdfGeneratedAt", i.pdfGeneratedAt ?: JSONObject.NULL)
                        put("createdAt", i.createdAt)
                        put("updatedAt", i.updatedAt)
                    })
                }
            })

            put("parts", JSONArray().apply {
                snapshot.parts.forEach { pt ->
                    put(JSONObject().apply {
                        put("id", pt.id)
                        put("invoiceId", pt.invoiceId)
                        put("partName", pt.partName)
                        put("partDescription", pt.partDescription)
                        put("quantity", pt.quantity)
                        put("purchasePricePaise", pt.purchasePricePaise)
                        put("sellingPricePaise", pt.sellingPricePaise)
                        put("totalPricePaise", pt.totalPricePaise)
                        put("isCustomItem", pt.isCustomItem)
                    })
                }
            })

            put("labours", JSONArray().apply {
                snapshot.labours.forEach { lb ->
                    put(JSONObject().apply {
                        put("id", lb.id)
                        put("invoiceId", lb.invoiceId)
                        put("category", lb.category)
                        put("description", lb.description)
                        put("chargePaise", lb.chargePaise)
                    })
                }
            })

            put("payments", JSONArray().apply {
                snapshot.payments.forEach { py ->
                    put(JSONObject().apply {
                        put("id", py.id)
                        put("invoiceId", py.invoiceId)
                        put("amountPaise", py.amountPaise)
                        put("paymentDate", py.paymentDate)
                        put("paymentMethod", py.paymentMethod.name)
                        put("referenceNote", py.referenceNote)
                    })
                }
            })

            put("udhariRecords", JSONArray().apply {
                snapshot.udhariRecords.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("invoiceId", u.invoiceId ?: JSONObject.NULL)
                        put("invoiceNumber", u.invoiceNumber)
                        put("customerId", u.customerId ?: JSONObject.NULL)
                        put("customerName", u.customerName)
                        put("customerMobile", u.customerMobile)
                        put("vehicleNumberPlate", u.vehicleNumberPlate)
                        put("bikeDetails", u.bikeDetails)
                        put("description", u.description)
                        put("totalUdhariPaise", u.totalUdhariPaise)
                        put("paidAgainstUdhariPaise", u.paidAgainstUdhariPaise)
                        put("balanceUdhariPaise", u.balanceUdhariPaise)
                        put("status", u.status)
                        put("udhariDate", u.udhariDate)
                        put("notes", u.notes)
                        put("updatedAt", u.updatedAt)
                    })
                }
            })

            put("paidRecords", JSONArray().apply {
                snapshot.paidRecords.forEach { pr ->
                    put(JSONObject().apply {
                        put("id", pr.id)
                        put("invoiceId", pr.invoiceId ?: JSONObject.NULL)
                        put("udhariId", pr.udhariId ?: JSONObject.NULL)
                        put("invoiceNumber", pr.invoiceNumber)
                        put("customerName", pr.customerName)
                        put("customerMobile", pr.customerMobile)
                        put("vehicleNumberPlate", pr.vehicleNumberPlate)
                        put("description", pr.description)
                        put("amountPaidPaise", pr.amountPaidPaise)
                        put("paymentMethod", pr.paymentMethod.name)
                        put("paidDate", pr.paidDate)
                        put("referenceNote", pr.referenceNote)
                        put("sourceType", pr.sourceType)
                    })
                }
            })

            put("dailySalesRecords", JSONArray().apply {
                snapshot.dailySalesRecords.forEach { d ->
                    put(JSONObject().apply {
                        put("dateKey", d.dateKey)
                        put("dateMillis", d.dateMillis)
                        put("billsCount", d.billsCount)
                        put("totalSalesPaise", d.totalSalesPaise)
                        put("totalReceivedPaise", d.totalReceivedPaise)
                        put("updatedAt", d.updatedAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun deserializeSnapshotFromJson(jsonString: String): FullBackupSnapshot {
        val root = JSONObject(jsonString)
        val format = root.optString("format")
        require(format == BACKUP_FORMAT) { "Invalid backup file format. Please select a GearUp Pro JSON backup." }
        val version = root.optInt("version", 0)
        require(version == BACKUP_VERSION) { "Unsupported backup version: $version" }

        val profileObj = root.optJSONObject("workshopProfile")
        val profile = profileObj?.let { p ->
            WorkshopProfileEntity(
                id = 1,
                workshopName = p.optString("workshopName"),
                logoPath = p.optString("logoPath"),
                ownerName = p.optString("ownerName"),
                mobileNumber = p.optString("mobileNumber"),
                whatsappNumber = p.optString("whatsappNumber"),
                address = p.optString("address"),
                city = p.optString("city"),
                state = p.optString("state"),
                gstNumber = p.optString("gstNumber"),
                emailAddress = p.optString("emailAddress"),
                updatedAt = p.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val customersArr = root.getJSONArray("customers")
        val customers = List(customersArr.length()) { idx ->
            val c = customersArr.getJSONObject(idx)
            CustomerEntity(
                id = c.getLong("id"),
                customerCode = c.getString("customerCode"),
                fullName = c.getString("fullName"),
                mobileNumber = c.getString("mobileNumber"),
                whatsappNumber = c.optString("whatsappNumber"),
                address = c.optString("address"),
                createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = c.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val vehiclesArr = root.getJSONArray("vehicles")
        val vehicles = List(vehiclesArr.length()) { idx ->
            val v = vehiclesArr.getJSONObject(idx)
            val plate = v.optString("numberPlate").ifBlank { v.optString("registrationNumber") }
            VehicleEntity(
                id = v.getLong("id"),
                customerId = v.getLong("customerId"),
                registrationNumber = plate,
                numberPlate = plate,
                brand = v.getString("brand"),
                model = v.getString("model"),
                variant = "",
                lastKmReading = v.optInt("lastKmReading", 0).coerceAtLeast(0),
                lastServiceDate = if (v.isNull("lastServiceDate")) null else v.optLong("lastServiceDate"),
                nextServiceReminderDate = if (v.isNull("nextServiceReminderDate")) null else v.optLong("nextServiceReminderDate"),
                updatedAt = v.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val invoicesArr = root.getJSONArray("invoices")
        val invoices = List(invoicesArr.length()) { idx ->
            val i = invoicesArr.getJSONObject(idx)
            val plate = i.optString("vehicleNumberPlate").ifBlank { i.optString("vehicleRegNumber") }
            InvoiceEntity(
                id = i.getLong("id"),
                invoiceNumber = i.getString("invoiceNumber"),
                invoiceDate = i.getLong("invoiceDate"),
                customerId = i.getLong("customerId"),
                vehicleId = i.getLong("vehicleId"),
                customerCode = i.getString("customerCode"),
                customerName = i.getString("customerName"),
                customerMobile = i.getString("customerMobile"),
                customerWhatsapp = i.optString("customerWhatsapp"),
                customerAddress = i.optString("customerAddress"),
                bikeBrand = i.getString("bikeBrand"),
                bikeModel = i.getString("bikeModel"),
                bikeVariant = "",
                vehicleRegNumber = "",
                vehicleNumberPlate = plate,
                kmReading = i.optInt("kmReading", 0).coerceAtLeast(0),
                serviceDate = i.optLong("serviceDate", i.getLong("invoiceDate")),
                nextServiceReminderDate = if (i.isNull("nextServiceReminderDate")) null else i.optLong("nextServiceReminderDate"),
                partsTotalPaise = i.getLong("partsTotalPaise").coerceAtLeast(0L),
                labourTotalPaise = i.getLong("labourTotalPaise").coerceAtLeast(0L),
                subtotalPaise = i.getLong("subtotalPaise").coerceAtLeast(0L),
                discountPaise = i.getLong("discountPaise").coerceAtLeast(0L),
                grandTotalPaise = i.getLong("grandTotalPaise").coerceAtLeast(0L),
                paidAmountPaise = i.getLong("paidAmountPaise").coerceAtLeast(0L),
                remainingDuePaise = i.getLong("remainingDuePaise").coerceAtLeast(0L),
                paymentStatus = runCatching { PaymentStatus.valueOf(i.getString("paymentStatus")) }
                    .getOrDefault(PaymentStatus.UNPAID),
                notes = i.optString("notes"),
                pdfFilePath = i.optString("pdfFilePath"),
                pdfGeneratedAt = if (i.isNull("pdfGeneratedAt")) null else i.optLong("pdfGeneratedAt"),
                createdAt = i.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = i.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val partsArr = root.getJSONArray("parts")
        val parts = List(partsArr.length()) { idx ->
            val pt = partsArr.getJSONObject(idx)
            InvoicePartEntity(
                id = pt.getLong("id"),
                invoiceId = pt.getLong("invoiceId"),
                partName = pt.getString("partName"),
                partDescription = pt.optString("partDescription"),
                quantity = pt.getInt("quantity").coerceAtLeast(1),
                purchasePricePaise = pt.optLong("purchasePricePaise", 0L).coerceAtLeast(0L),
                sellingPricePaise = pt.getLong("sellingPricePaise").coerceAtLeast(0L),
                totalPricePaise = pt.getLong("totalPricePaise").coerceAtLeast(0L),
                isCustomItem = pt.optBoolean("isCustomItem", false)
            )
        }

        val laboursArr = root.getJSONArray("labours")
        val labours = List(laboursArr.length()) { idx ->
            val lb = laboursArr.getJSONObject(idx)
            InvoiceLabourEntity(
                id = lb.getLong("id"),
                invoiceId = lb.getLong("invoiceId"),
                category = lb.getString("category"),
                description = lb.optString("description"),
                chargePaise = lb.getLong("chargePaise").coerceAtLeast(0L)
            )
        }

        val paymentsArr = root.getJSONArray("payments")
        val payments = List(paymentsArr.length()) { idx ->
            val py = paymentsArr.getJSONObject(idx)
            PaymentEntity(
                id = py.getLong("id"),
                invoiceId = py.getLong("invoiceId"),
                amountPaise = py.getLong("amountPaise").coerceAtLeast(0L),
                paymentDate = py.getLong("paymentDate"),
                paymentMethod = runCatching { PaymentMethod.valueOf(py.getString("paymentMethod")) }
                    .getOrDefault(PaymentMethod.CASH),
                referenceNote = py.optString("referenceNote")
            )
        }

        val udhariArr = root.optJSONArray("udhariRecords")
        val udhariRecords = if (udhariArr != null) {
            List(udhariArr.length()) { idx ->
                val u = udhariArr.getJSONObject(idx)
                UdhariRecordEntity(
                    id = u.getLong("id"),
                    invoiceId = if (u.isNull("invoiceId")) null else u.optLong("invoiceId"),
                    invoiceNumber = u.optString("invoiceNumber"),
                    customerId = if (u.isNull("customerId")) null else u.optLong("customerId"),
                    customerName = u.getString("customerName"),
                    customerMobile = u.getString("customerMobile"),
                    vehicleNumberPlate = u.optString("vehicleNumberPlate"),
                    bikeDetails = u.optString("bikeDetails"),
                    description = u.optString("description"),
                    totalUdhariPaise = u.getLong("totalUdhariPaise").coerceAtLeast(0L),
                    paidAgainstUdhariPaise = u.optLong("paidAgainstUdhariPaise", 0L).coerceAtLeast(0L),
                    balanceUdhariPaise = u.getLong("balanceUdhariPaise").coerceAtLeast(0L),
                    status = u.optString("status", "PENDING"),
                    udhariDate = u.optLong("udhariDate", System.currentTimeMillis()),
                    notes = u.optString("notes"),
                    updatedAt = u.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        } else emptyList()

        val paidArr = root.optJSONArray("paidRecords")
        val paidRecords = if (paidArr != null) {
            List(paidArr.length()) { idx ->
                val pr = paidArr.getJSONObject(idx)
                PaidRecordEntity(
                    id = pr.getLong("id"),
                    invoiceId = if (pr.isNull("invoiceId")) null else pr.optLong("invoiceId"),
                    udhariId = if (pr.isNull("udhariId")) null else pr.optLong("udhariId"),
                    invoiceNumber = pr.optString("invoiceNumber"),
                    customerName = pr.getString("customerName"),
                    customerMobile = pr.getString("customerMobile"),
                    vehicleNumberPlate = pr.optString("vehicleNumberPlate"),
                    description = pr.optString("description"),
                    amountPaidPaise = pr.getLong("amountPaidPaise").coerceAtLeast(0L),
                    paymentMethod = runCatching { PaymentMethod.valueOf(pr.getString("paymentMethod")) }
                        .getOrDefault(PaymentMethod.CASH),
                    paidDate = pr.optLong("paidDate", System.currentTimeMillis()),
                    referenceNote = pr.optString("referenceNote"),
                    sourceType = pr.optString("sourceType", "INVOICE_FULL")
                )
            }
        } else emptyList()

        val dailyArr = root.optJSONArray("dailySalesRecords")
        val dailySalesRecords = if (dailyArr != null) {
            List(dailyArr.length()) { idx ->
                val d = dailyArr.getJSONObject(idx)
                DailySalesRecordEntity(
                    dateKey = d.getString("dateKey"),
                    dateMillis = d.getLong("dateMillis"),
                    billsCount = d.optInt("billsCount", 0).coerceAtLeast(0),
                    totalSalesPaise = d.optLong("totalSalesPaise", 0L).coerceAtLeast(0L),
                    totalReceivedPaise = d.optLong("totalReceivedPaise", 0L).coerceAtLeast(0L),
                    updatedAt = d.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        } else emptyList()

        return FullBackupSnapshot(
            workshopProfile = profile,
            customers = customers,
            vehicles = vehicles,
            invoices = invoices,
            parts = parts,
            labours = labours,
            payments = payments,
            udhariRecords = udhariRecords,
            paidRecords = paidRecords,
            dailySalesRecords = dailySalesRecords
        )
    }

    fun exportInvoicesCsv(records: List<InvoiceFullRecord>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Invoice Number,Invoice Date,Customer Code,Customer Name,Mobile,Number Plate,Brand,Model,KM Reading,Parts Total (INR),Services Total (INR),Subtotal (INR),Discount (INR),Grand Total (INR),Paid Amount (INR),Remaining Due (INR),Payment Status,Payment Methods,Notes"
        )
        records.forEach { rec ->
            val inv = rec.invoice
            val methods = rec.payments.joinToString(" / ") { it.paymentMethod.displayLabel }
            fun paiseToInrPlain(p: Long): String = "${p / 100}.${(p % 100).toString().padStart(2, '0')}"
            val cols = listOf(
                inv.invoiceNumber,
                DateUtils.formatIsoDate(inv.invoiceDate),
                inv.customerCode,
                inv.customerName,
                inv.customerMobile,
                inv.vehicleNumberPlate,
                inv.bikeBrand,
                inv.bikeModel,
                inv.kmReading.toString(),
                paiseToInrPlain(inv.partsTotalPaise),
                paiseToInrPlain(inv.labourTotalPaise),
                paiseToInrPlain(inv.subtotalPaise),
                paiseToInrPlain(inv.discountPaise),
                paiseToInrPlain(inv.grandTotalPaise),
                paiseToInrPlain(inv.paidAmountPaise),
                paiseToInrPlain(inv.remainingDuePaise),
                inv.paymentStatus.displayLabel,
                methods,
                inv.notes
            ).map { csvEscape(it) }
            sb.appendLine(cols.joinToString(","))
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
