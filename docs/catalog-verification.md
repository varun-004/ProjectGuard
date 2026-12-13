# Catalog Verification Report (`projectguard_test`)

- **Verified On:** 2026-12-11
- **Database:** `jdbc:mysql://localhost:3306/projectguard_test`
- **Seeder Ordering:**
  - `DataSeeder` annotated `@Order(1)` — seeds engineering branches, project domains, skills, technologies, assessment questions, and initial reference/admin accounts.
  - `ProjectCatalogSeeder` annotated `@Order(2)` — seeds 25 curated catalog projects after reference data is guaranteed present.
- **Idempotency & Non-Overwrite Verification:**
  - `DataSeeder` uses lookup-or-create helpers (`branch`, `domain`, `skill`, `tech`, etc.) and skips duplicate inserts on re-run.
  - `ProjectCatalogSeeder.seedCatalogProject(...)` skips updating/overwriting when `findByTitleAndIsCatalogTrue(title)` returns an existing project (`if (existing.isPresent()) return;`), preventing duplicate rows and preserving existing records across restarts.
  - Verified in `Item4SeederIdempotencyTest`: re-running `dataSeeder.run()` and `projectCatalogSeeder.run()` keeps exact catalog count (`25`), leaves all table counts unchanged, and preserves customized description fields on existing catalog rows.

## Verified 25 Catalog Projects

| ID | Title | Domain | Complexity | Required Skills | Technologies | Requirements | Target Branches | Missing / Duplicate |
|---|---|---|---|---:|---:|---:|---:|---|
| 1 | Clinical Decision Support for Early Sepsis Risk Stratification in ICU Telemetry | AI / Machine Learning | ADVANCED | 7 | 2 | 2 | 6 | None |
| 2 | Multispectral Crop Stress and Nitrogen Deficiency Detection System for Precision Agriculture | AI / Machine Learning | INTERMEDIATE | 7 | 2 | 2 | 6 | None |
| 3 | Automated Payment Dispute Resolution and Clearinghouse Settlement Audit Engine | Web Development | ADVANCED | 8 | 1 | 2 | 6 | None |
| 4 | Cold-Chain Pharmaceutical Custody & Real-Time Temperature Excursion Audit System | Web Development | INTERMEDIATE | 7 | 1 | 2 | 6 | None |
| 5 | Offline-First Maternal & Child Health Remote Monitoring App for Community Health Workers | Mobile App Development | INTERMEDIATE | 5 | 2 | 2 | 6 | None |
| 6 | Urban Water Distribution Leakage & Non-Revenue Water Detection Engine | Data Science & Analytics | ADVANCED | 7 | 2 | 2 | 4 | None |
| 7 | Zero-Trust Microsegmentation Policy Validator & Lateral Movement Threat Detector | Cyber Security | ADVANCED | 6 | 2 | 2 | 6 | None |
| 8 | Multi-Cloud Disaster Recovery Orchestration Engine with Automated State Reconciliation | Cloud Computing | ADVANCED | 6 | 2 | 2 | 6 | None |
| 9 | Distributed Low-Power LoRaWAN Air Quality Monitoring & Environmental Hazard Early Warning Mesh | IoT | INTERMEDIATE | 6 | 2 | 2 | 3 | None |
| 10 | CAN Bus Telematics Gateway for Electric Vehicle Battery Health & Thermal Runaway Alerting | Embedded Systems | ADVANCED | 6 | 2 | 2 | 3 | None |
| 11 | Hardware-Accelerated Cryptographic Coprocessor for Edge IoT Security on FPGA | VLSI / Digital Design | ADVANCED | 7 | 2 | 2 | 1 | None |
| 12 | Autonomous Mobile Inventory Scanning Robot with 2D LiDAR SLAM & Obstacle Avoidance | Robotics & Automation | ADVANCED | 6 | 2 | 2 | 4 | None |
| 13 | Substation Microgrid Islanding & Black-Start Coordination System with PMU Telemetry | Electrical Power Systems | ADVANCED | 7 | 2 | 2 | 2 | None |
| 14 | Adaptive Solar PV Maximum Power Point Tracking (MPPT) with Battery State-of-Health Optimizer | Renewable Energy | INTERMEDIATE | 6 | 2 | 2 | 2 | None |
| 15 | Field-Oriented Control (FOC) Permanent Magnet Synchronous Motor Drive for Light Electric Vehicles | Electrical Drives & Control | ADVANCED | 6 | 2 | 2 | 2 | None |
| 16 | Modular Industrial Upper-Limb Exoskeleton for Assembly Line Musculoskeletal Strain Reduction | CAD / Product Design | INTERMEDIATE | 7 | 2 | 2 | 1 | None |
| 17 | Acoustic Emission & Vibration Sensor Array for CNC Milling Tool Wear Prognostics | Manufacturing | INTERMEDIATE | 7 | 2 | 2 | 1 | None |
| 18 | Electro-Hydraulic Brake-by-Wire Control Unit with Anti-Lock & Regenerative Blending | Automotive Engineering | ADVANCED | 6 | 2 | 2 | 2 | None |
| 19 | Phase Change Material (PCM) Thermal Management Enclosure for EV Battery Packs in Tropical Climates | Thermal Engineering | INTERMEDIATE | 5 | 2 | 2 | 1 | None |
| 20 | Seismic Fragility Assessment & Tuned Liquid Column Damper Retrofit for Multi-Storey RCC Structures | Structural Engineering | ADVANCED | 7 | 2 | 2 | 1 | None |
| 21 | 4D BIM-Integrated Construction Progress Verification & Embodied Carbon Tracking System | Construction Technology | INTERMEDIATE | 7 | 1 | 2 | 1 | None |
| 22 | Rainfall-Triggered Hill Slope Stability Monitoring & Early Warning Landslide Array | Geotechnical Engineering | ADVANCED | 7 | 2 | 2 | 1 | None |
| 23 | Computer Vision-Assisted Adaptive Traffic Signal Controller with Emergency Vehicle Preemption | Transportation Engineering | INTERMEDIATE | 6 | 2 | 2 | 3 | None |
| 24 | Decentralized Greywater Membrane Bioreactor with Solar UV Disinfection for Campus Re-Use | Environmental Engineering | INTERMEDIATE | 6 | 2 | 2 | 1 | None |
| 25 | Catchment-Scale Flash Flood Inundation Modeling & Distributed Retention Basin Sizing | Water Resources Engineering | ADVANCED | 7 | 2 | 2 | 1 | None |

**Summary:** `25/25` catalog projects present after startup and after re-running seeders; `0` missing catalog entries, `0` duplicates, and every project has domain, required skills, technologies, requirements, complexity level, and target branches populated.

