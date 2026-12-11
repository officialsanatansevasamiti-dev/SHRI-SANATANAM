<?php
/**
 * Sanatanam Granthalay - Personalized Isht Devta Logo API
 * Endpoint for storing and fetching user Isht Devta logo preferences with verified membership check.
 */

header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type, Authorization, X-Sanatanam-Identity");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit();
}

// Database Connection Settings (Update as per shrisanatanam.com production environment)
$host = "localhost";
$db_name = "shrisana_granthalay";
$username = "shrisana_dbuser";
$password = "SANATANAM_SECURE_DB_PASS";

try {
    $pdo = new PDO("mysql:host=$host;dbname=$db_name;charset=utf8mb4", $username, $password, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC
    ]);
} catch (PDOException $e) {
    echo json_encode(["status" => "error", "message" => "Database connection failed: " . $e->getMessage()]);
    exit();
}

$method = $_SERVER['REQUEST_METHOD'];
$identity = $_SERVER['HTTP_X_SANATANAM_IDENTITY'] ?? $_GET['identity'] ?? $_POST['identity'] ?? '';

if (empty($identity)) {
    echo json_encode(["status" => "error", "message" => "Unauthorized: Missing Sanatanam Identity"]);
    exit();
}

// Allowed Isht Devta keys
$allowed_deities = ['default', 'krishna', 'radha', 'ram', 'shiv', 'durga', 'kali', 'ganesh', 'hanuman'];

// Allowed verified membership plan codes
$eligible_plans = [
    'silver_monthly_verified', 'silver_yearly_verified',
    'gold_lifetime_verified', 'bhagwa_verified',
    'child_monthly_verified', 'child_yearly_verified', 'child_lifetime_verified'
];

/**
 * Helper function to check if user has active eligible membership
 */
function checkMembership($pdo, $identity) {
    global $eligible_plans;
    
    $stmt = $pdo->prepare("SELECT plan_code, expires_at, status FROM user_memberships WHERE identity = ? AND status = 'active' ORDER BY updated_at DESC LIMIT 1");
    $stmt->execute([$identity]);
    $membership = $stmt->fetch();
    
    if (!$membership) {
        // Fallback check in users table
        $stmtUser = $pdo->prepare("SELECT current_plan_code, membership_expires_at FROM users WHERE identity = ? LIMIT 1");
        $stmtUser->execute([$identity]);
        $user = $stmtUser->fetch();
        if ($user) {
            $planCode = strtolower(trim($user['current_plan_code'] ?? ''));
            $expiresAt = strtotime($user['membership_expires_at'] ?? '0');
            if (in_array($planCode, $eligible_plans) && ($expiresAt == 0 || $expiresAt > time())) {
                return ['eligible' => true, 'plan_code' => $planCode];
            }
        }
        return ['eligible' => false, 'reason' => 'No active verified membership found.'];
    }
    
    $planCode = strtolower(trim($membership['plan_code']));
    $expiresAt = strtotime($membership['expires_at'] ?? '0');
    
    if (in_array($planCode, $eligible_plans) && ($expiresAt == 0 || $expiresAt > time())) {
        return ['eligible' => true, 'plan_code' => $planCode];
    }
    
    return ['eligible' => false, 'reason' => 'Membership expired or ineligible plan.'];
}

if ($method === 'GET') {
    // Fetch current user preference
    $membershipCheck = checkMembership($pdo, $identity);
    
    $stmt = $pdo->prepare("SELECT selected_deity, updated_at FROM user_isht_logos WHERE identity = ? LIMIT 1");
    $stmt->execute([$identity]);
    $row = $stmt->fetch();
    
    $selectedDeity = $row['selected_deity'] ?? 'default';
    
    // If membership is no longer active, reset to default automatically
    if (!$membershipCheck['eligible'] && $selectedDeity !== 'default') {
        $updateStmt = $pdo->prepare("UPDATE user_isht_logos SET selected_deity = 'default', updated_at = NOW() WHERE identity = ?");
        $updateStmt->execute([$identity]);
        $selectedDeity = 'default';
    }
    
    echo json_encode([
        "status" => "success",
        "identity" => $identity,
        "is_eligible" => $membershipCheck['eligible'],
        "membership_info" => $membershipCheck,
        "selected_deity" => $selectedDeity,
        "allowed_deities" => $allowed_deities
    ]);
    exit();
}

if ($method === 'POST') {
    $input = json_decode(file_get_contents('php://input'), true);
    $selectedDeity = strtolower(trim($input['selected_deity'] ?? 'default'));
    
    if (!in_array($selectedDeity, $allowed_deities)) {
        echo json_encode(["status" => "error", "message" => "Invalid deity selection."]);
        exit();
    }
    
    $membershipCheck = checkMembership($pdo, $identity);
    if (!$membershipCheck['eligible'] && $selectedDeity !== 'default') {
        echo json_encode([
            "status" => "error", 
            "message" => "Isht Devta logo customization is reserved for verified members only. Please upgrade your membership.",
            "is_eligible" => false
        ]);
        exit();
    }
    
    // Upsert preference
    $stmt = $pdo->prepare("INSERT INTO user_isht_logos (identity, selected_deity, updated_at) VALUES (?, ?, NOW()) ON DUPLICATE KEY UPDATE selected_deity = VALUES(selected_deity), updated_at = NOW()");
    $stmt->execute([$identity, $selectedDeity]);
    
    echo json_encode([
        "status" => "success",
        "message" => "Isht Devta logo updated successfully.",
        "identity" => $identity,
        "selected_deity" => $selectedDeity,
        "is_eligible" => true
    ]);
    exit();
}

echo json_encode(["status" => "error", "message" => "Method not supported."]);
?>
