package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Cheque

/** مخزن [Cheque]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface ChequeRepository : ListRepository<Cheque> {}
