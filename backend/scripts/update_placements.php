<?php
require_once dirname(__DIR__) . '/config/database.php';

$db = getDatabaseConnection();

// Clear old records
$db->exec("DELETE FROM placement_drives");

$placements = [
    [
        'id'                    => 'place_1',
        'company_name'          => 'Microsoft University Recruitment 2027',
        'company_logo'          => 'https://upload.wikimedia.org/wikipedia/commons/4/44/Microsoft_logo.svg',
        'drive_title'           => 'Campus Placement Drive - Software Engineer (SDE-1)',
        'role'                  => 'Software Development Engineer (Cloud & AI Systems)',
        'package_amount'        => '$135,000 / annum (₹28 LPA)',
        'eligibility_criteria'  => 'Students from ANY recognized college or university: CGPA 7.5+ in B.Tech / M.Tech / MCA (Batch 2026 / 2027) with no active backlogs.',
        'drive_date'            => '15 Dec 2026',
        'location'              => 'Virtual & On-Campus Assessment',
        'status'                => 'Ongoing',
        'description'           => 'Microsoft Campus & University Recruitment Drive for 2026/2027 graduates. Open to students from all colleges nationwide. Hiring across Azure Cloud, Developer Tools, Windows, and AI Infrastructure teams.',
        'rounds'                => json_encode([
            'Online Aptitude & Coding Assessment (LeetCode Medium-Hard)',
            'Technical Interview 1: Data Structures & Algorithms',
            'Technical Interview 2: System Architecture & Problem Solving',
            'AA (As Appropriate) Leadership & Culture Fit Round'
        ]),
        'registration_deadline' => '08 Dec 2026',
        'college_eligibility'   => 'Open to All Colleges',
        'target_audience'       => 'Students & Freshers from ANY college (Batch 2026/2027)'
    ],
    [
        'id'                    => 'place_2',
        'company_name'          => 'Google University Graduate Hiring 2027',
        'company_logo'          => 'https://upload.wikimedia.org/wikipedia/commons/2/2f/Google_2015_logo.svg',
        'drive_title'           => 'Early Career Associate Software Engineer Drive',
        'role'                  => 'Associate Mobile & Cloud Software Engineer',
        'package_amount'        => '$145,000 / annum (₹32 LPA)',
        'eligibility_criteria'  => 'Open to students & freshers from ALL colleges: B.E / B.Tech / B.Sc CS graduates (Batch 2026 / 2027) with strong foundation in DSA and Kotlin / Java / Python / C++.',
        'drive_date'            => '22 Dec 2026',
        'location'              => 'Pan-India Virtual Assessment',
        'status'                => 'Upcoming',
        'description'           => 'Google is hiring upcoming graduates for Android ecosystem, Google Cloud, and search intelligence engineering teams. Open to eligible students from any university.',
        'rounds'                => json_encode([
            'Google Online Challenge (GOC - 2 Algorithmic Problems)',
            'Technical Virtual Interview 1 (DSA & Clean Code)',
            'Technical Virtual Interview 2 (Concurrency & Data Structures)',
            'Googleiness & Leadership Evaluation'
        ]),
        'registration_deadline' => '12 Dec 2026',
        'college_eligibility'   => 'Open to All Colleges',
        'target_audience'       => 'Students & Freshers from ANY college (Batch 2026/2027)'
    ],
    [
        'id'                    => 'place_3',
        'company_name'          => 'TCS On-Campus Placement Drive 2027',
        'company_logo'          => '',
        'drive_title'           => 'Institutional Campus Recruitment Drive',
        'role'                  => 'Systems Engineer & Graduate Digital Specialist',
        'package_amount'        => '₹9.0 LPA - ₹11.5 LPA',
        'eligibility_criteria'  => 'RESTRICTED: Only respective host college students can apply. Must be registered with the college Placement Cell with minimum 65% aggregate.',
        'drive_date'            => '04 Jan 2027',
        'location'              => 'Host College Campus Auditorium',
        'status'                => 'Upcoming',
        'description'           => 'Exclusive institutional recruitment drive. NOTE: Students from other colleges are NOT eligible for this specific drive; you must be an officially enrolled student of the host college to enter the assessment hall.',
        'rounds'                => json_encode([
            'College Verification & Placement Cell Admit Card Verification',
            'TCS National Qualifier Test (NQT) - In-Campus Lab Proctored',
            'Technical Assessment & System Programming Interview',
            'Management & HR Fitment Round'
        ]),
        'registration_deadline' => '24 Dec 2026',
        'college_eligibility'   => 'Respective College Students Only',
        'target_audience'       => 'Host College Registered Students Only (Batch 2026/2027)'
    ],
    [
        'id'                    => 'place_4',
        'company_name'          => 'Amazon Campus Next-Gen Recruitment 2027',
        'company_logo'          => 'https://upload.wikimedia.org/wikipedia/commons/a/a9/Amazon_logo.svg',
        'drive_title'           => 'University SDE-1 Recruitment Drive',
        'role'                  => 'Graduate SDE - Mobile & Distributed Systems',
        'package_amount'        => '$130,000 / annum (₹26 LPA)',
        'eligibility_criteria'  => 'Open to all colleges: Graduating students of 2026 / 2027 across all engineering streams with solid OOP & DSA fundamentals.',
        'drive_date'            => '10 Jan 2027',
        'location'              => 'National Virtual Assessment',
        'status'                => 'Upcoming',
        'description'           => 'Amazon hiring drive for graduate software engineers to build next-generation AWS services, customer fulfillment platforms, and mobile shopping experiences. Open to all colleges across India.',
        'rounds'                => json_encode([
            'Online Assessment (Debugging + 2 Coding Problems + Work Simulation)',
            'Technical Round 1 (Problem Solving & Complexity Analysis)',
            'Technical Round 2 (Object-Oriented Design & Code Quality)',
            'Bar Raiser & Amazon Leadership Principles Round'
        ]),
        'registration_deadline' => '28 Dec 2026',
        'college_eligibility'   => 'Open to All Colleges',
        'target_audience'       => 'Students & Freshers from ANY college (Batch 2026/2027)'
    ],
    [
        'id'                    => 'place_5',
        'company_name'          => 'Canonical (Ubuntu) Graduate Engineering Drive',
        'company_logo'          => '',
        'drive_title'           => 'Global Early Career Open Source Engineering Drive',
        'role'                  => 'Associate Software Engineer - Linux & Cloud Infrastructure',
        'package_amount'        => '$115,000 / annum (₹22 LPA)',
        'eligibility_criteria'  => 'Open to students & jobseekers worldwide: Recent and upcoming 2026/2027 graduates passionate about open-source, Linux internals, Go, Python, or C++.',
        'drive_date'            => '18 Jan 2027',
        'location'              => 'Remote (Global / EMEA / APAC)',
        'status'                => 'Upcoming',
        'description'           => 'Canonical is hiring upcoming software engineering graduates to shape the open-source future of Ubuntu, MicroK8s, and Cloud Native Infrastructure. Open to students and jobseekers from any college or country.',
        'rounds'                => json_encode([
            'Standardized Written Engineering Screening',
            'Practical Coding & Open Source Work Sample Review',
            'Technical Architecture Interview with Engineering Lead',
            'Final Executive & Values Alignment Interview'
        ]),
        'registration_deadline' => '05 Jan 2027',
        'college_eligibility'   => 'Open to All Colleges',
        'target_audience'       => 'Students & Jobseekers from ANY college / Worldwide'
    ]
];

$stmt = $db->prepare("
    INSERT INTO placement_drives (
        id, company_name, company_logo, drive_title, role, package_amount,
        eligibility_criteria, drive_date, location, status, description,
        rounds, registration_deadline, college_eligibility, target_audience, created_at
    ) VALUES (
        :id, :company_name, :company_logo, :drive_title, :role, :package_amount,
        :eligibility_criteria, :drive_date, :location, :status, :description,
        :rounds, :registration_deadline, :college_eligibility, :target_audience, NOW()
    )
");

foreach ($placements as $p) {
    $stmt->execute([
        ':id'                    => $p['id'],
        ':company_name'          => $p['company_name'],
        ':company_logo'          => $p['company_logo'],
        ':drive_title'           => $p['drive_title'],
        ':role'                  => $p['role'],
        ':package_amount'        => $p['package_amount'],
        ':eligibility_criteria'  => $p['eligibility_criteria'],
        ':drive_date'            => $p['drive_date'],
        ':location'              => $p['location'],
        ':status'                => $p['status'],
        ':description'           => $p['description'],
        ':rounds'                => $p['rounds'],
        ':registration_deadline' => $p['registration_deadline'],
        ':college_eligibility'   => $p['college_eligibility'],
        ':target_audience'       => $p['target_audience']
    ]);
    echo "Inserted: " . $p['company_name'] . " [" . $p['college_eligibility'] . "]\n";
}

echo "Database updated successfully with college eligibility specifications.\n";
