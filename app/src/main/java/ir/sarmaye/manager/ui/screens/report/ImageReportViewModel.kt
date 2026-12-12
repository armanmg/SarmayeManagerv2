package ir.sarmaye.manager.ui.screens.report

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.reports.ImageReportData
import ir.sarmaye.manager.reports.OpeningReceiptData
import ir.sarmaye.manager.reports.PreDecisionReceiptData
import javax.inject.Inject

@HiltViewModel
class ImageReportViewModel @Inject constructor(
    private val repository: SarmayeRepository
) : ViewModel() {

    suspend fun loadReportData(transactionId: Long): ImageReportData? {
        val tx = repository.getTransactionById(transactionId) ?: return null
        val details = repository.getInvestmentWithDetails(tx.investmentId) ?: return null
        val nextInv = repository.getChildInvestment(tx.investmentId)
        return ImageReportData(
            customer = details.customer,
            investment = details.investment,
            transaction = tx,
            nextInvestment = nextInv
        )
    }

    suspend fun loadOpeningReceiptData(investmentId: Long): OpeningReceiptData? {
        val details = repository.getInvestmentWithDetails(investmentId) ?: return null
        return OpeningReceiptData(
            customer = details.customer,
            investment = details.investment
        )
    }

    suspend fun loadPreDecisionReceiptData(
        investmentId: Long,
        calculatedProfit: Double,
        profitType: ProfitType,
        profitValue: Double
    ): PreDecisionReceiptData? {
        val details = repository.getInvestmentWithDetails(investmentId) ?: return null
        return PreDecisionReceiptData(
            customer = details.customer,
            investment = details.investment,
            calculatedProfit = calculatedProfit,
            profitType = profitType,
            profitValue = profitValue
        )
    }
}
