-- Step 5: Seed core subjects (Mathematics, Science, English) and class-wise lessons for Classes 5-10

INSERT INTO subjects (name, description, icon) VALUES
    ('Mathematics', 'Build strong number sense, geometry, algebra, and problem-solving skills.', 'calculator'),
    ('Science', 'Explore physics, chemistry, biology, and everyday natural phenomena.', 'flask'),
    ('English', 'Improve grammar, reading comprehension, vocabulary, and writing clarity.', 'book')
ON CONFLICT (name) DO NOTHING;

-- Mathematics Lessons (Classes 5-10)
INSERT INTO lessons (subject_id, grade, title, topic, summary, content, order_index)
SELECT s.id, v.grade, v.title, v.topic, v.summary, v.content, v.order_index
FROM subjects s
JOIN (VALUES
    (5, 'Understanding Fractions', 'Fractions',
     'Learn how numerators, denominators, and equivalent fractions work in everyday life.',
     'A fraction represents equal parts of a whole. The bottom number (denominator) tells how many equal parts the whole is divided into, and the top number (numerator) tells how many parts we have. For example, if a roti is cut into 4 equal slices and you eat 3, you ate 3/4. Equivalent fractions like 1/2 and 2/4 represent the exact same amount because multiplying or dividing both top and bottom by the same non-zero number keeps the value unchanged.',
     1),
    (5, 'Perimeter and Area Basics', 'Measurement',
     'Measure boundaries (perimeter) and surface space (area) of rectangles and squares.',
     'Perimeter is the total distance around the outside of a shape. For a rectangle of length L and width W, Perimeter = 2 x (L + W). Area measures how much flat surface is inside the shape: Area = L x W. Farmers use perimeter to calculate fencing needed for a field, and area to estimate how many seeds or tiles fit inside.',
     2),
    (6, 'Ratios and Proportions', 'Ratios',
     'Compare two quantities using ratios and solve simple proportion problems.',
     'A ratio compares two quantities of the same unit using division, written as a:b. For example, mixing 2 cups of water with 1 cup of milk gives a ratio of 2:1. Two ratios are in proportion when they simplify to the same fraction, such as 2:1 = 6:3. Proportions help scale recipes, read map distances, and compare prices.',
     1),
    (6, 'Introduction to Integers', 'Integers',
     'Work with positive numbers, negative numbers, and zero on the number line.',
     'Integers include positive whole numbers (1, 2, 3...), zero (0), and negative whole numbers (-1, -2, -3...). On a number line, numbers increase as you move right and decrease as you move left. Adding a negative number moves left, while subtracting a negative number is the same as adding a positive number. Real-life uses include temperatures below zero and elevations below sea level.',
     2),
    (7, 'Operations on Fractions & Decimals', 'Fractions & Decimals',
     'Convert between fractions and decimals and perform accurate arithmetic.',
     'Every fraction can be written as a decimal by dividing the numerator by the denominator: 1/4 = 0.25 and 3/5 = 0.6. To add or subtract decimals, always align the decimal points vertically. When multiplying decimals, multiply as whole numbers first, then count the total decimal places in both factors to place the decimal point in the product.',
     1),
    (7, 'Simple Linear Equations', 'Linear Equations',
     'Solve one-variable equations using balanced operations on both sides.',
     'An equation states that two expressions are equal, like 2x + 3 = 11. Think of it as a balanced weighing scale: whatever operation you apply to the left side, you must also apply to the right side. First subtract 3 from both sides to get 2x = 8, then divide both sides by 2 to find x = 4. Always substitute your answer back into the original equation to verify.',
     2),
    (8, 'Laws of Exponents & Powers', 'Exponents',
     'Simplify large numbers and repeated multiplication using exponent laws.',
     'An exponent tells how many times a base number is multiplied by itself: a^n. Key laws for non-zero base a include: (1) a^m x a^n = a^(m+n), (2) a^m / a^n = a^(m-n), (3) (a^m)^n = a^(m*n), and (4) a^0 = 1. Scientists use powers of 10 in scientific notation to write huge distances and tiny cell sizes compactly.',
     1),
    (8, 'Linear Equations & Word Problems', 'Linear Equations',
     'Translate real-world age, money, and distance problems into equations.',
     'To solve word problems, choose a variable like x for the unknown quantity, write relationships from the problem statement as an equation, and solve step by step. For example, if a pen costs Rs 5 more than a pencil and together they cost Rs 25, let pencil = x, pen = x + 5, so 2x + 5 = 25, giving x = 10.',
     2),
    (9, 'Polynomials and Identities', 'Polynomials',
     'Identify degree and terms of polynomials and apply algebraic identities.',
     'A polynomial is an algebraic expression with whole-number exponents on variables, such as 3x^2 + 2x - 5. The highest power of the variable is its degree (here, 2). Standard identities speed up calculations: (a + b)^2 = a^2 + 2ab + b^2, (a - b)^2 = a^2 - 2ab + b^2, and a^2 - b^2 = (a + b)(a - b).',
     1),
    (9, 'Triangles and Pythagoras Theorem', 'Geometry',
     'Understand congruence rules and calculate sides of right-angled triangles.',
     'In any right-angled triangle, the side opposite the 90-degree angle is the longest side, called the hypotenuse (c). Pythagoras theorem states that a^2 + b^2 = c^2. For example, a triangle with legs 3 cm and 4 cm has hypotenuse sqrt(9 + 16) = 5 cm. Builders use 3-4-5 triangles to verify perfect right angles.',
     2),
    (10, 'Quadratic Equations', 'Quadratic Equations',
     'Solve second-degree equations by factorization and the quadratic formula.',
     'A quadratic equation has the standard form ax^2 + bx + c = 0 where a is not 0. You can solve it by splitting the middle term or using the quadratic formula: x = (-b +/- sqrt(b^2 - 4ac)) / (2a). The expression D = b^2 - 4ac is the discriminant: if D > 0 there are two distinct real roots, if D = 0 one repeated real root, and if D < 0 no real roots.',
     1),
    (10, 'Introduction to Trigonometry', 'Trigonometry',
     'Connect angles and side ratios in right-angled triangles using sin, cos, and tan.',
     'For an acute angle theta in a right triangle: sin(theta) = Opposite / Hypotenuse, cos(theta) = Adjacent / Hypotenuse, and tan(theta) = Opposite / Adjacent. Standard values at 30, 45, and 60 degrees help measure heights of trees, towers, and buildings without climbing them.',
     2)
) AS v(grade, title, topic, summary, content, order_index)
ON s.name = 'Mathematics'
ON CONFLICT (subject_id, grade, title) DO NOTHING;

-- Science Lessons (Classes 5-10)
INSERT INTO lessons (subject_id, grade, title, topic, summary, content, order_index)
SELECT s.id, v.grade, v.title, v.topic, v.summary, v.content, v.order_index
FROM subjects s
JOIN (VALUES
    (5, 'States of Matter', 'Matter',
     'Compare solids, liquids, and gases and how heating or cooling changes them.',
     'Everything around us is matter and exists mainly in three states: solid, liquid, and gas. Solids have fixed shape and volume because particles are tightly packed. Liquids have fixed volume but flow to take the container shape. Gases spread out to fill any available space. Heating ice melts it into liquid water, and boiling turns it into water vapor.',
     1),
    (5, 'Parts of a Plant & Seed Dispersal', 'Plant Biology',
     'Discover how roots, stems, leaves, and flowers support plant survival.',
     'Roots anchor the plant and absorb water and minerals from soil. Stems transport water upward and food downward. Leaves use sunlight, water, and carbon dioxide to make food through photosynthesis. Seeds travel away from the parent plant by wind, water, animals, or bursting pods so new plants have room to grow.',
     2),
    (6, 'Components of Food & Nutrition', 'Nutrition',
     'Identify carbohydrates, proteins, fats, vitamins, and minerals in a balanced diet.',
     'Our body needs five main nutrient groups plus water and dietary fiber. Carbohydrates (rice, wheat, millets) give quick energy. Proteins (pulses, eggs, milk) build and repair body tissues. Fats store energy, while vitamins and minerals protect against deficiency diseases like scurvy (lack of Vitamin C) and anemia (lack of iron).',
     1),
    (6, 'Electricity & Simple Circuits', 'Electricity',
     'Understand electric cells, switches, conductors, and insulators.',
     'An electric circuit provides a closed path for current to flow from the positive terminal of a cell, through a bulb or device, and back to the negative terminal. When a switch is open, the path is broken and current stops. Materials like copper and aluminum are conductors that allow current, while plastic and dry wood are insulators that block it.',
     2),
    (7, 'Nutrition in Plants & Photosynthesis', 'Plant Biology',
     'Explore how green plants make their own food using chlorophyll and sunlight.',
     'Green plants are autotrophs because they make food using photosynthesis. Leaves take in carbon dioxide through tiny pores called stomata, absorb water through roots, and use sunlight captured by green pigment chlorophyll to produce glucose (sugar) and release oxygen. Without photosynthesis, life on Earth would lack food and oxygen.',
     1),
    (7, 'Acids, Bases, and Indicators', 'Acids & Bases',
     'Distinguish acids and bases using natural indicators like litmus and turmeric.',
     'Acids taste sour (like lemon juice and curd) and turn blue litmus paper red. Bases feel soapy and bitter (like baking soda solution and soap) and turn red litmus paper blue. Natural indicators like turmeric turn reddish-brown in base. Mixing an acid and a base in proper amounts causes neutralization, forming salt and water.',
     2),
    (8, 'Force and Pressure', 'Force & Motion',
     'See how pushes, pulls, surface area, and atmospheric pressure affect objects.',
     'A force is a push or pull that can change an object''s speed, direction, or shape. Pressure is force divided by the area on which it acts: Pressure = Force / Area. A sharp knife cuts easily because its tiny edge area creates high pressure with the same push, while wide tractor tires reduce pressure so they do not sink into soft soil.',
     1),
    (8, 'Microorganisms: Friends and Foe', 'Microbiology',
     'Learn how helpful microbes make curd and vaccines while harmful ones cause disease.',
     'Microorganisms include bacteria, fungi, protozoa, and algae—too small to see without a microscope. Helpful bacteria like Lactobacillus turn milk into curd, and yeast helps bread rise. Nitrogen-fixing Rhizobium bacteria enrich soil for crops. Harmful microbes spoil food or cause diseases, which is why clean water, boiling, and vaccinations protect health.',
     2),
    (9, 'Laws of Motion & Inertia', 'Physics',
     'Understand Newton''s three laws of motion using everyday examples.',
     'Newton''s First Law (Inertia) states an object keeps its state of rest or uniform motion unless an external force acts on it—that is why passengers jerk forward when a bus brakes suddenly. The Second Law states Force = mass x acceleration (F = ma). The Third Law states every action has an equal and opposite reaction, like a boat moving backward when you step onto shore.',
     1),
    (9, 'Cell: The Fundamental Unit of Life', 'Cell Biology',
     'Compare plant and animal cells and learn the jobs of key organelles.',
     'Every living organism is made of cells. The plasma membrane controls what enters and leaves the cell, the nucleus stores DNA and directs activities, and mitochondria generate usable energy (ATP). Plant cells also have a rigid cell wall for support and chloroplasts for photosynthesis, which animal cells do not have.',
     2),
    (10, 'Chemical Reactions and Equations', 'Chemistry',
     'Balance chemical equations and recognize combination, decomposition, and redox reactions.',
     'In a chemical reaction, reactants rearrange atoms to form new products without creating or destroying mass. Always balance equations so each element has equal atoms on both sides (for example, 2H2 + O2 -> 2H2O). Key types include combination, decomposition, displacement, and oxidation-reduction (redox) reactions such as rusting of iron.',
     1),
    (10, 'Life Processes: Respiration & Circulation', 'Human Biology',
     'Trace how cells release energy from glucose and how blood transports oxygen.',
     'Respiration breaks down glucose inside cells to release energy. Aerobic respiration uses oxygen and produces much more energy than anaerobic respiration. In humans, the heart pumps oxygen-rich blood from the lungs through arteries to all body tissues, and veins carry carbon-dioxide-rich blood back to the lungs.',
     2)
) AS v(grade, title, topic, summary, content, order_index)
ON s.name = 'Science'
ON CONFLICT (subject_id, grade, title) DO NOTHING;

-- English Lessons (Classes 5-10)
INSERT INTO lessons (subject_id, grade, title, topic, summary, content, order_index)
SELECT s.id, v.grade, v.title, v.topic, v.summary, v.content, v.order_index
FROM subjects s
JOIN (VALUES
    (5, 'Nouns, Pronouns, and Adjectives', 'Parts of Speech',
     'Build clear sentences by choosing accurate naming and describing words.',
     'A noun names a person, place, animal, or thing (teacher, village, river, book). A pronoun replaces a noun to avoid repetition (he, she, it, they). An adjective describes a noun by telling kind, color, or quantity (clean water, three books, bright morning). Using specific adjectives makes stories and answers vivid.',
     1),
    (5, 'Simple Present & Past Tense', 'Tenses',
     'Describe daily habits and completed past events with correct verb forms.',
     'Use the Simple Present tense for habits and general facts: "She walks to school every day" and "The sun rises in the east." Add -s or -es when the subject is he, she, or a singular noun. Use the Simple Past tense for completed actions: "Yesterday we planted five saplings."',
     2),
    (6, 'Prepositions of Place and Time', 'Prepositions',
     'Use in, on, at, between, and under accurately in sentences.',
     'Prepositions link nouns or pronouns to other words in a sentence. For time: use "at" for exact clock times (at 7:30 AM), "on" for days and dates (on Monday), and "in" for months, years, and seasons (in July). For place: "in" means inside an enclosed space, "on" means resting on a surface, and "at" indicates a specific point.',
     1),
    (6, 'Paragraph Writing & Topic Sentences', 'Writing Skills',
     'Organize ideas into clear paragraphs with a main idea and supporting details.',
     'A strong paragraph focuses on one main idea. Start with a topic sentence that states the main point, follow with 2-4 supporting sentences that give reasons or examples, and finish with a concluding sentence. Linking words like "first", "because", "however", and "finally" help readers follow your thought smoothly.',
     2),
    (7, 'Active and Passive Voice', 'Voice',
     'Transform sentences between active and passive voice while keeping tense accurate.',
     'In active voice, the subject performs the action: "Asha solved the puzzle." In passive voice, the receiver becomes the subject: "The puzzle was solved by Asha." Active voice is direct and energetic for storytelling, while passive voice is useful in science reports or notices when the action matters more than who did it.',
     1),
    (7, 'Direct and Indirect Speech', 'Reported Speech',
     'Report what someone said accurately by adjusting pronouns and verb tenses.',
     'Direct speech quotes exact words inside quotation marks: Ravi said, "I am reading a science book." Indirect (reported) speech shares the meaning without quotes: Ravi said that he was reading a science book. Notice that present tense usually shifts back to past tense, and pronouns like "I" change to match the speaker.',
     2),
    (8, 'Modals and Conditionals', 'Grammar & Usage',
     'Express ability, permission, advice, and cause-and-effect conditions clearly.',
     'Modal verbs like can, could, may, must, and should add meaning to main verbs: "You must wear a helmet" shows necessity, while "You should revise daily" gives advice. First conditionals describe real future possibilities: "If it rains today, the crops will grow well" (If + simple present, will + base verb).',
     1),
    (8, 'Reading Comprehension Strategies', 'Comprehension',
     'Find main ideas, infer word meanings from context, and answer accurately.',
     'Good readers preview headings first, read once for the overall meaning, and then scan for specific facts. When you meet an unfamiliar word, look at the neighboring words and contrast clues to infer its meaning instead of stopping. Always base answers on evidence in the passage.',
     2),
    (9, 'Complex Sentences & Clauses', 'Sentence Structure',
     'Combine ideas effectively using independent and subordinate clauses.',
     'An independent clause expresses a complete thought on its own, while a dependent (subordinate) clause relies on a main clause and starts with words like because, although, when, or which. Example: "Although the road was muddy, every student reached school on time." Varying sentence structure makes essays clear and persuasive.',
     1),
    (9, 'Formal Letter & Application Writing', 'Writing Skills',
     'Write polite, well-structured letters to principals, officials, or editors.',
     'A formal letter follows a clear layout: sender address, date, receiver designation and address, a concise subject line, respectful salutation, 2-3 short body paragraphs stating the purpose and request clearly, and a formal sign-off ("Yours sincerely"). Keep tone polite, factual, and free of slang.',
     2),
    (10, 'Subject-Verb Concord & Editing', 'Grammar & Editing',
     'Spot and fix common agreement errors with collective nouns and indefinite pronouns.',
     'A verb must agree with its true subject in number. Words like "each", "everyone", and "neither" take singular verbs: "Each of the students has a notebook." When subjects are joined by "either...or" or "neither...nor", the verb agrees with the nearer subject. Careful editing catches most exam grammar errors.',
     1),
    (10, 'Analytical Paragraph & Argumentation', 'Writing Skills',
     'Summarize charts, data, and viewpoints logically with evidence.',
     'An analytical paragraph interprets given data or facts in about 100-120 words. Begin by introducing what the data shows, highlight the highest and lowest trends with exact figures, compare key differences using phrases like "in contrast" or "significantly higher", and conclude with a concise overall takeaway.',
     2)
) AS v(grade, title, topic, summary, content, order_index)
ON s.name = 'English'
ON CONFLICT (subject_id, grade, title) DO NOTHING;
