package com.example.demo.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Single source of truth for the platform's paper categories, grouped by
 * scientific domain. DataInitializer seeds every entry into the categories
 * table exactly once — names duplicated across domains in the source list are
 * collapsed to their first occurrence, so no duplicate category rows exist.
 * Adding categories later = adding one string here; no code changes needed.
 */
public final class CategoryCatalog {

    private CategoryCatalog() {
    }

    // Each row: { domain, category, category, ... }
    private static final String[][] GROUPS = {
        {"Computer Science & Information Technology",
            "Artificial Intelligence", "Machine Learning", "Deep Learning",
            "Natural Language Processing (NLP)", "Computer Vision", "Generative AI",
            "Large Language Models (LLMs)", "Reinforcement Learning", "Robotics",
            "Autonomous Systems", "Human-Computer Interaction", "Information Retrieval",
            "Knowledge Representation", "Expert Systems", "Computer Graphics",
            "Game Development", "Software Engineering", "Software Architecture",
            "Programming Languages", "Algorithms & Data Structures", "Distributed Systems",
            "Operating Systems", "Database Systems", "Data Engineering", "Data Science",
            "Big Data", "Cloud Computing", "Edge Computing", "Quantum Computing",
            "High-Performance Computing", "Parallel Computing", "Computer Networks",
            "Network Security", "Cybersecurity", "Cryptography", "Digital Forensics",
            "Blockchain", "Internet of Things (IoT)", "Embedded Systems",
            "Computer Architecture", "Mobile Computing", "Web Technologies",
            "Information Technology", "DevOps", "Site Reliability Engineering",
            "Human-Centered Computing"},
        {"Mathematics & Statistics",
            "Pure Mathematics", "Applied Mathematics", "Algebra", "Geometry",
            "Number Theory", "Calculus", "Differential Equations", "Mathematical Logic",
            "Discrete Mathematics", "Probability Theory", "Statistics",
            "Bayesian Statistics", "Mathematical Modeling", "Optimization",
            "Numerical Analysis", "Computational Mathematics", "Operations Research"},
        {"Physics",
            "Theoretical Physics", "Experimental Physics", "Quantum Physics",
            "Quantum Mechanics", "Particle Physics", "Nuclear Physics", "Astrophysics",
            "Cosmology", "Condensed Matter Physics", "Materials Physics", "Optics",
            "Photonics", "Plasma Physics", "Thermodynamics", "Fluid Dynamics",
            "Solid State Physics", "Biophysics", "Geophysics", "Medical Physics"},
        {"Chemistry",
            "Organic Chemistry", "Inorganic Chemistry", "Physical Chemistry",
            "Analytical Chemistry", "Biochemistry", "Computational Chemistry",
            "Medicinal Chemistry", "Materials Chemistry", "Polymer Chemistry",
            "Environmental Chemistry", "Nanochemistry", "Electrochemistry",
            "Photochemistry", "Chemical Engineering"},
        {"Biology & Life Sciences",
            "Molecular Biology", "Cell Biology", "Microbiology", "Genetics", "Genomics",
            "Bioinformatics", "Computational Biology", "Biotechnology",
            "Synthetic Biology", "Evolutionary Biology", "Ecology", "Marine Biology",
            "Botany", "Zoology", "Neuroscience", "Immunology", "Virology",
            "Parasitology", "Structural Biology", "Developmental Biology",
            "Systems Biology", "Environmental Biology"},
        {"Medicine & Healthcare",
            "Medicine", "Public Health", "Epidemiology", "Clinical Research",
            "Medical Imaging", "Radiology", "Oncology", "Cardiology", "Neurology",
            "Psychiatry", "Pediatrics", "Surgery", "Dermatology", "Pharmacology",
            "Pharmaceutical Sciences", "Biomedical Engineering", "Medical Informatics",
            "Health Informatics", "Digital Health", "Telemedicine",
            "Healthcare Management", "Nursing", "Dentistry", "Nutrition & Dietetics",
            "Physiotherapy", "Rehabilitation Sciences"},
        {"Engineering",
            "Mechanical Engineering", "Civil Engineering", "Electrical Engineering",
            "Electronics Engineering", "Computer Engineering", "Aerospace Engineering",
            "Automotive Engineering", "Environmental Engineering", "Industrial Engineering",
            "Manufacturing Engineering", "Materials Engineering", "Mechatronics",
            "Robotics Engineering", "Structural Engineering", "Transportation Engineering",
            "Geotechnical Engineering", "Water Resources Engineering",
            "Petroleum Engineering", "Nuclear Engineering", "Renewable Energy Engineering",
            "Telecommunications Engineering", "Control Systems Engineering",
            "Power Systems Engineering"},
        {"Environmental & Earth Sciences",
            "Environmental Science", "Climate Science", "Climate Change",
            "Sustainability", "Renewable Energy", "Energy Systems",
            "Atmospheric Science", "Meteorology", "Oceanography", "Geology",
            "Hydrology", "Soil Science", "Earth Sciences", "Natural Resource Management",
            "Conservation Science", "Environmental Policy", "Disaster Management"},
        {"Social Sciences",
            "Psychology", "Sociology", "Anthropology", "Economics", "Political Science",
            "International Relations", "Geography", "Demography", "Social Psychology",
            "Behavioral Science", "Cognitive Science", "Communication Studies",
            "Media Studies", "Gender Studies", "Development Studies", "Public Policy",
            "Public Administration", "Criminology", "Social Work", "Education",
            "Linguistics"},
        {"Business & Management",
            "Business Administration", "Management", "Marketing", "Digital Marketing",
            "Finance", "Accounting", "Entrepreneurship", "Business Analytics",
            "Financial Technology (FinTech)", "Human Resource Management",
            "Operations Management", "Supply Chain Management", "Project Management",
            "Strategic Management", "International Business", "Organizational Behavior",
            "Corporate Governance", "Risk Management", "Investment Management",
            "Banking", "Insurance", "E-Commerce", "Consumer Behavior"},
        {"Humanities & Arts",
            "History", "Philosophy", "Literature", "Languages", "Cultural Studies",
            "Religious Studies", "Ethics", "Political Philosophy", "Archaeology",
            "Classical Studies", "Art History", "Fine Arts", "Music", "Performing Arts",
            "Film Studies", "Visual Arts", "Digital Humanities", "Architecture", "Design"},
        {"Law & Policy",
            "Law", "Constitutional Law", "Criminal Law", "Civil Law", "Corporate Law",
            "International Law", "Intellectual Property Law", "Cyber Law",
            "Environmental Law", "Human Rights", "Legal Studies", "Technology Law",
            "Data Privacy", "Policy Studies", "Governance"},
        {"Agriculture & Food Sciences",
            "Agricultural Science", "Agronomy", "Horticulture", "Plant Science",
            "Agricultural Engineering", "Animal Science", "Veterinary Science",
            "Food Science", "Food Technology", "Food Safety",
            "Agricultural Biotechnology", "Precision Agriculture",
            "Sustainable Agriculture", "Aquaculture", "Fisheries Science"},
        {"Architecture & Design",
            "Urban Planning", "Urban Design", "Landscape Architecture",
            "Interior Design", "Product Design", "Graphic Design", "Interaction Design",
            "User Experience (UX)", "User Interface (UI)", "Sustainable Design",
            "Computational Design"},
        {"Interdisciplinary & Emerging Technologies",
            "Interdisciplinary Research", "Computational Science", "Data-Driven Science",
            "Digital Transformation", "Technology & Society", "Science & Technology Studies",
            "AI Ethics", "AI Safety", "Responsible AI", "Explainable AI",
            "Human-AI Interaction", "Computational Social Science", "Computational Medicine",
            "Computational Neuroscience", "Bioengineering", "Nanotechnology",
            "Nanomaterials", "Smart Cities", "Smart Infrastructure", "Autonomous Vehicles",
            "Space Technology", "Space Science", "Quantum Information",
            "Quantum Cryptography", "Cyber-Physical Systems", "Digital Twins",
            "Extended Reality (XR)", "Virtual Reality (VR)", "Augmented Reality (AR)",
            "Metaverse Research"}
    };

    // Domain → ordered category names. Insertion order = UI group order.
    public static Map<String, List<String>> catalog() {
        Map<String, List<String>> catalog = new LinkedHashMap<>();
        for (String[] group : GROUPS) {
            catalog.put(group[0], List.of(group).subList(1, group.length));
        }
        return catalog;
    }
}