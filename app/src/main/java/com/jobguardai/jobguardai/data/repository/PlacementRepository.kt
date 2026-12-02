package com.jobguardai.jobguardai.data.repository

import com.jobguardai.jobguardai.data.model.Placement
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.RetrofitClient

class PlacementRepository(
    private val apiService: ApiService = RetrofitClient.getApiService()
) {
    private val demoPlacements = listOf(
        Placement(
            id = "place_1",
            companyName = "Microsoft University Recruitment 2027",
            driveTitle = "Campus Placement Drive - Software Engineer (SDE-1)",
            role = "Software Development Engineer (Cloud & AI Systems)",
            packageAmount = "$135,000 / annum (₹28 LPA)",
            eligibilityCriteria = "Students from ANY recognized college or university: CGPA 7.5+ in B.Tech / M.Tech / MCA (Batch 2026 / 2027) with no active backlogs.",
            driveDate = "15 Dec 2026",
            location = "Virtual & On-Campus Assessment",
            status = "Ongoing",
            description = "Microsoft Campus & University Recruitment Drive for 2026/2027 graduates. Open to students from all colleges nationwide. Hiring across Azure Cloud, Developer Tools, Windows, and AI Infrastructure teams.",
            rounds = listOf("Online Aptitude & Coding Assessment", "Technical Interview 1: Data Structures & Algorithms", "Technical Interview 2: System Architecture & Problem Solving", "AA (As Appropriate) Leadership & Culture Fit Round"),
            registrationDeadline = "08 Dec 2026",
            collegeEligibility = "Open to All Colleges",
            targetAudience = "Students & Freshers from ANY college (Batch 2026/2027)"
        ),
        Placement(
            id = "place_2",
            companyName = "Google University Graduate Hiring 2027",
            driveTitle = "Early Career Associate Software Engineer Drive",
            role = "Associate Mobile & Cloud Software Engineer",
            packageAmount = "$145,000 / annum (₹32 LPA)",
            eligibilityCriteria = "Open to students & freshers from ALL colleges: B.E / B.Tech / B.Sc CS graduates (Batch 2026 / 2027) with strong foundation in DSA and Kotlin / Java / Python / C++.",
            driveDate = "22 Dec 2026",
            location = "Pan-India Virtual Assessment",
            status = "Upcoming",
            description = "Google is hiring upcoming graduates for Android ecosystem, Google Cloud, and search intelligence engineering teams. Open to eligible students from any university.",
            rounds = listOf("Google Online Challenge (GOC - 2 Algorithmic Problems)", "Technical Virtual Interview 1 (DSA & Clean Code)", "Technical Virtual Interview 2 (Concurrency & Data Structures)", "Googleiness & Leadership Evaluation"),
            registrationDeadline = "12 Dec 2026",
            collegeEligibility = "Open to All Colleges",
            targetAudience = "Students & Freshers from ANY college (Batch 2026/2027)"
        ),
        Placement(
            id = "place_3",
            companyName = "TCS On-Campus Placement Drive 2027",
            driveTitle = "Institutional Campus Recruitment Drive",
            role = "Systems Engineer & Graduate Digital Specialist",
            packageAmount = "₹9.0 LPA - ₹11.5 LPA",
            eligibilityCriteria = "RESTRICTED: Only respective host college students can apply. Must be registered with the college Placement Cell with minimum 65% aggregate.",
            driveDate = "04 Jan 2027",
            location = "Host College Campus Auditorium",
            status = "Upcoming",
            description = "Exclusive institutional recruitment drive. NOTE: Students from other colleges are NOT eligible for this specific drive; you must be an officially enrolled student of the host college to enter the assessment hall.",
            rounds = listOf("College Verification & Placement Cell Admit Card Verification", "TCS National Qualifier Test (NQT) - In-Campus Lab Proctored", "Technical Assessment & System Programming Interview", "Management & HR Fitment Round"),
            registrationDeadline = "24 Dec 2026",
            collegeEligibility = "Respective College Students Only",
            targetAudience = "Host College Registered Students Only (Batch 2026/2027)"
        ),
        Placement(
            id = "place_4",
            companyName = "Amazon Campus Next-Gen Recruitment 2027",
            driveTitle = "University SDE-1 Recruitment Drive",
            role = "Graduate SDE - Mobile & Distributed Systems",
            packageAmount = "$130,000 / annum (₹26 LPA)",
            eligibilityCriteria = "Open to all colleges: Graduating students of 2026 / 2027 across all engineering streams with solid OOP & DSA fundamentals.",
            driveDate = "10 Jan 2027",
            location = "National Virtual Assessment",
            status = "Upcoming",
            description = "Amazon hiring drive for graduate software engineers to build next-generation AWS services, customer fulfillment platforms, and mobile shopping experiences. Open to all colleges across India.",
            rounds = listOf("Online Assessment (Debugging + 2 Coding Problems + Work Simulation)", "Technical Round 1 (Problem Solving & Complexity Analysis)", "Technical Round 2 (Object-Oriented Design & Code Quality)", "Bar Raiser & Amazon Leadership Principles Round"),
            registrationDeadline = "28 Dec 2026",
            collegeEligibility = "Open to All Colleges",
            targetAudience = "Students & Freshers from ANY college (Batch 2026/2027)"
        ),
        Placement(
            id = "place_5",
            companyName = "Canonical (Ubuntu) Graduate Engineering Drive",
            driveTitle = "Global Early Career Open Source Engineering Drive",
            role = "Associate Software Engineer - Linux & Cloud Infrastructure",
            packageAmount = "$115,000 / annum (₹22 LPA)",
            eligibilityCriteria = "Open to students & jobseekers worldwide: Recent and upcoming 2026/2027 graduates passionate about open-source, Linux internals, Go, Python, or C++.",
            driveDate = "18 Jan 2027",
            location = "Remote (Global / EMEA / APAC)",
            status = "Upcoming",
            description = "Canonical is hiring upcoming software engineering graduates to shape the open-source future of Ubuntu, MicroK8s, and Cloud Native Infrastructure. Open to students and jobseekers from any college or country.",
            rounds = listOf("Standardized Written Engineering Screening", "Practical Coding & Open Source Work Sample Review", "Technical Architecture Interview with Engineering Lead", "Final Executive & Values Alignment Interview"),
            registrationDeadline = "05 Jan 2027",
            collegeEligibility = "Open to All Colleges",
            targetAudience = "Students & Jobseekers from ANY college / Worldwide"
        )
    )

    suspend fun getPlacements(): List<Placement> {
        try {
            val response = apiService.getPlacements()
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()!!.data
                if (!list.isNullOrEmpty()) return list
            }
        } catch (e: Exception) {
            // Fallback
        }
        return demoPlacements
    }

    suspend fun getPlacementById(id: String): Placement? {
        try {
            val response = apiService.getPlacementById(id)
            if (response.isSuccessful && response.body()?.success == true) {
                val p = response.body()!!.data
                if (p != null) return p
            }
        } catch (e: Exception) {
            // Fallback
        }
        return demoPlacements.find { it.id == id } ?: demoPlacements.first()
    }
}
