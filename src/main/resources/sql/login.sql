create or replace NONEDITIONABLE PROCEDURE add_admin_procedure (
    p_userid      IN  VARCHAR2,
    p_username    IN  VARCHAR2,
    p_contact     IN  VARCHAR2,
    p_password    IN  VARCHAR2,
    p_courtid     IN  NUMBER,
    p_designation IN  VARCHAR2,
    p_status      OUT VARCHAR2
) AS
    v_count NUMBER;
BEGIN
    -- Duplicate checking logic execution bounds
SELECT COUNT(*) INTO v_count FROM COURT_USER WHERE USER_ID = p_userid;

IF v_count > 0 THEN
        p_status := 'USER_ALREADY_EXISTS';
        RETURN;
END IF;

    -- Step 1: Insert into Master User table with the mandatory Court selection layout mapping
INSERT INTO COURT_USER (USER_ID, USER_NAME, CONTACT, ROLE, PASSWORD, COURTID)
VALUES (p_userid, p_username, p_contact, 'ADMIN', p_password, p_courtid);

-- Step 2: Insert into Subtype table mapping 1:1 schema properties
INSERT INTO COURT_ADMIN (ADMIN_ID, DESIGNATION)
VALUES (p_userid, p_designation);

p_status := 'SUCCESS';
EXCEPTION
    WHEN OTHERS THEN
        p_status := 'FAILURE';
END;



create or replace NONEDITIONABLE PROCEDURE add_court(
    p_courtname IN VARCHAR2,
    p_district IN VARCHAR2,
    p_status OUT VARCHAR2
)
AS
BEGIN
    /* Insert values into the COURT table. courtid is skipped because it is an Identity column */
INSERT INTO COURT (courtname, district)
VALUES (p_courtname, p_district);

p_status := 'SUCCESS';

EXCEPTION
    WHEN OTHERS THEN
        p_status := 'FAILED';
END;


create or replace NONEDITIONABLE PROCEDURE add_court_room_sp (
    p_room_id IN VARCHAR2,
    p_court_id IN NUMBER,
    p_room_type IN VARCHAR2,
    p_status OUT VARCHAR2
) AS
BEGIN
INSERT INTO COURT_ROOM (RoomID, CourtID, RoomType)
VALUES (p_room_id, p_court_id, p_room_type);

COMMIT;
p_status := 'SUCCESS';
EXCEPTION
    WHEN DUP_VAL_ON_INDEX THEN
        p_status := 'DUPLICATE_ROOM_COMBINATION';
WHEN OTHERS THEN
        ROLLBACK;
        p_status := 'DB_ERROR';
END;


create or replace NONEDITIONABLE PROCEDURE add_judge_procedure(
    p_userid IN VARCHAR2,
    p_username IN VARCHAR2,
    p_contact IN VARCHAR2,
    p_password IN VARCHAR2,
    p_courtname IN VARCHAR2,
    p_qualification IN VARCHAR2,
    p_specialization IN VARCHAR2,
    p_experience IN NUMBER,
    p_status OUT VARCHAR2
)
AS
    v_courtid NUMBER;
BEGIN

SELECT courtid INTO v_courtid
FROM COURT
WHERE courtname = p_courtname;


INSERT INTO COURT_USER (USER_ID, USER_NAME, CONTACT, ROLE, Password, courtid)
VALUES (p_userid, p_username, p_contact, 'Judge', p_password, v_courtid);


INSERT INTO JUDGE (Judge_ID, Qualification, Specialization, ExperienceYears)
VALUES (p_userid, p_qualification, p_specialization, p_experience);


COMMIT;
p_status := 'SUCCESS';

EXCEPTION
    WHEN NO_DATA_FOUND THEN
        ROLLBACK;
        p_status := 'COURT_NOT_FOUND';
WHEN DUP_VAL_ON_INDEX THEN
        ROLLBACK;
        p_status := 'USER_ALREADY_EXISTS';
WHEN OTHERS THEN
        ROLLBACK;
        p_status := 'FAILED';
END;



create or replace NONEDITIONABLE PROCEDURE add_stenographer_procedure (
    p_userid       IN  VARCHAR2,
    p_username     IN  VARCHAR2,
    p_contact      IN  VARCHAR2,
    p_password     IN  VARCHAR2,
    p_assigneddate IN  DATE,
    p_courtid      IN  NUMBER,   -- Naya Parameter for Court ID Mapping
    p_status       OUT VARCHAR2
) AS
    v_count NUMBER;
BEGIN
    -- Check if user identity already exists inside system bounds
SELECT COUNT(*) INTO v_count FROM COURT_USER WHERE USER_ID = p_userid;

IF v_count > 0 THEN
        p_status := 'USER_ALREADY_EXISTS';
        RETURN;
END IF;

    -- Step 1: Insert into Master User table along with the Mandatory Court ID reference
INSERT INTO COURT_USER (USER_ID, USER_NAME, CONTACT, ROLE, PASSWORD, COURTID)
VALUES (p_userid, p_username, p_contact, 'STENOGRAPHER', p_password, p_courtid);

-- Step 2: Insert into Subtype table mapping 1:1 foreign reference
INSERT INTO STENOGRAPHER (STENO_ID, ASSIGNEDDATE)
VALUES (p_userid, p_assigneddate);

p_status := 'SUCCESS';
EXCEPTION
    WHEN OTHERS THEN
        p_status := 'FAILURE';
END;



create or replace NONEDITIONABLE PROCEDURE add_stenographer_skill_procedure (
    p_steno_id IN VARCHAR2,
    p_skill    IN VARCHAR2
) AS
BEGIN
    -- Insert multi-valued property row mapped against foreign user context
INSERT INTO STENOGRAPHER_SKILL (STENO_ID, SKILL)
VALUES (p_steno_id, p_skill);
END;


create or replace NONEDITIONABLE PROCEDURE assign_case_lawyer (
    p_CaseID             IN NUMBER,
    p_LicenseNo          IN VARCHAR2,
    p_RepresentationSide IN VARCHAR2,
    p_StatusMessage      OUT VARCHAR2
) AS
    v_CaseCount   NUMBER;
    v_LawyerCount NUMBER;
BEGIN
    -- 1. Verify existence of the Case Record
SELECT COUNT(*) INTO v_CaseCount FROM CASE WHERE Case_ID = p_CaseID;
IF v_CaseCount = 0 THEN
        p_StatusMessage := 'CASE_NOT_FOUND';
        RETURN;
END IF;

    -- 2. Verify existence of the Lawyer License Number
SELECT COUNT(*) INTO v_LawyerCount FROM LAWYER WHERE LicenseNo = p_LicenseNo;
IF v_LawyerCount = 0 THEN
        p_StatusMessage := 'LAWYER_NOT_FOUND';
        RETURN;
END IF;

    -- 3. Check if the same lawyer is already assigned to THIS specific case
SELECT COUNT(*) INTO v_LawyerCount
FROM CASE_LAWYER
WHERE CASE_ID = p_CaseID AND LICENSENO = p_LicenseNo;

IF v_LawyerCount > 0 THEN
        p_StatusMessage := 'ALREADY_ASSIGNED';
        RETURN;
END IF;

    -- 4. Execute Insertion into target table structure
INSERT INTO CASE_LAWYER (CASE_ID, LICENSENO, REPRESENTATIONPARTY)
VALUES (p_CaseID, p_LicenseNo, p_RepresentationSide);

p_StatusMessage := 'SUCCESS';
COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        p_StatusMessage := 'DATABASE_ERROR';
END;




create or replace NONEDITIONABLE PROCEDURE change_user_password_procedure (
    p_userid      IN  VARCHAR2,
    p_newpassword IN  VARCHAR2,
    p_status      OUT VARCHAR2
) AS
    v_count NUMBER;
BEGIN
    -- Check if the target user identity actually exists inside COURT_USER bounds
SELECT COUNT(*) INTO v_count FROM COURT_USER WHERE USER_ID = p_userid;

IF v_count = 0 THEN
        p_status := 'USER_NOT_FOUND';
        RETURN;
END IF;

    -- Update the master record with the new secure credentials string
UPDATE COURT_USER
SET PASSWORD = p_newpassword
WHERE USER_ID = p_userid;

p_status := 'SUCCESS';
EXCEPTION
    WHEN OTHERS THEN
        p_status := 'FAILURE';
END;





create or replace NONEDITIONABLE PROCEDURE file_complete_case (
    p_CaseTitle       IN VARCHAR2,
    p_CaseType        IN NUMBER,
    p_CourtName       IN VARCHAR2,
    p_FilingDate      IN DATE,
    p_Description     IN VARCHAR2,
    p_PlaintiffID     IN NUMBER,
    p_DefendantID     IN NUMBER,
    p_GeneratedCaseID OUT NUMBER
) AS
    v_CaseID NUMBER;
    v_CourtID NUMBER;
BEGIN
    -- 1. Get Court ID from Name
SELECT CourtID INTO v_CourtID FROM COURT WHERE CourtName = p_CourtName;

-- 2. Insert into CASE table
INSERT INTO CASE (CaseTitle, CaseType, CourtID, FillingDate, Status, Description)
VALUES (p_CaseTitle, p_CaseType, v_CourtID, p_FilingDate, 'Filed', p_Description)
    RETURNING Case_ID INTO v_CaseID;

-- 3. Bind Litigants
INSERT INTO CASE_PARTY (Party_ID, Case_ID, Role) VALUES (p_PlaintiffID, v_CaseID, 'Plaintiff');
INSERT INTO CASE_PARTY (Party_ID, Case_ID, Role) VALUES (p_DefendantID, v_CaseID, 'Defendant');

p_GeneratedCaseID := v_CaseID;
COMMIT;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        p_GeneratedCaseID := -2; -- Court name not found
WHEN OTHERS THEN
        p_GeneratedCaseID := -1;
ROLLBACK;
END;




create or replace NONEDITIONABLE PROCEDURE get_dashboard_counts_procedure (
    p_court_count OUT NUMBER,
    p_judge_count OUT NUMBER,
    p_admin_count OUT NUMBER,
    p_steno_count OUT NUMBER
) AS
BEGIN
SELECT COUNT(*) INTO p_court_count FROM COURT;
SELECT COUNT(*) INTO p_judge_count FROM JUDGE;
SELECT COUNT(*) INTO p_admin_count FROM COURT_ADMIN;
SELECT COUNT(*) INTO p_steno_count FROM STENOGRAPHER;
EXCEPTION
    WHEN OTHERS THEN
        p_court_count := 0;
        p_judge_count := 0;
        p_admin_count := 0;
        p_steno_count := 0;
END;




create or replace NONEDITIONABLE PROCEDURE get_lawyer_status_sp (
    p_license IN VARCHAR2,
    p_name OUT VARCHAR2,
    p_status OUT VARCHAR2
) AS
BEGIN
SELECT LawyerName, STATUS
INTO p_name, p_status
FROM LAWYER
WHERE LicenseNo = p_license;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        p_name := NULL;
        p_status := NULL;
WHEN OTHERS THEN
        p_name := NULL;
        p_status := NULL;
END;



create or replace NONEDITIONABLE PROCEDURE insert_defendant_party (
    p_PartyName        IN VARCHAR2,
    p_CNIC             IN VARCHAR2,
    p_Email            IN VARCHAR2,
    p_Address          IN VARCHAR2,
    p_DateOfBirth      IN DATE,
    p_AppearanceStatus IN VARCHAR2,
    p_GeneratedID      OUT NUMBER -- Passed back to Java
) AS
    v_GeneratedID NUMBER;
BEGIN
INSERT INTO PARTY (PartyName, CNIC, Email, Address, Role, DateOfBirth)
VALUES (p_PartyName, p_CNIC, p_Email, p_Address, 'Defendant', p_DateOfBirth)
    RETURNING Part_ID INTO v_GeneratedID;

INSERT INTO DEFENDANT (Defendant_ID, AppearanceStatus)
VALUES (v_GeneratedID, p_AppearanceStatus);

p_GeneratedID := v_GeneratedID; -- Identity mapping back
COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        p_GeneratedID := -1;
ROLLBACK;
RAISE;
END;




create or replace NONEDITIONABLE PROCEDURE insert_plaintiff_party (
    p_PartyName   IN VARCHAR2,
    p_CNIC        IN VARCHAR2,
    p_Email       IN VARCHAR2,
    p_Address     IN VARCHAR2,
    p_DateOfBirth IN DATE,
    p_GeneratedID OUT NUMBER -- Passed back to Java
) AS
    v_GeneratedID NUMBER;
BEGIN
INSERT INTO PARTY (PartyName, CNIC, Email, Address, Role, DateOfBirth)
VALUES (p_PartyName, p_CNIC, p_Email, p_Address, 'Plaintiff', p_DateOfBirth)
    RETURNING Part_ID INTO v_GeneratedID;

INSERT INTO PLAINTIFF (Plaintiff_ID, Status)
VALUES (v_GeneratedID, 'Active');

p_GeneratedID := v_GeneratedID; -- Identity mapping back
COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        p_GeneratedID := -1;
ROLLBACK;
RAISE;
END;





create or replace NONEDITIONABLE PROCEDURE insert_witness_party (
    p_PartyName   IN VARCHAR2,
    p_CNIC        IN VARCHAR2,
    p_Email       IN VARCHAR2,
    p_Address     IN VARCHAR2,
    p_DateOfBirth IN DATE,
    p_GeneratedID OUT NUMBER -- Passed back to Java
) AS
    v_GeneratedID NUMBER;
BEGIN
INSERT INTO PARTY (PartyName, CNIC, Email, Address, Role, DateOfBirth)
VALUES (p_PartyName, p_CNIC, p_Email, p_Address, 'Witness', p_DateOfBirth)
    RETURNING Part_ID INTO v_GeneratedID;

INSERT INTO WITNESS (Witness_ID, Statement)
VALUES (v_GeneratedID, NULL);

p_GeneratedID := v_GeneratedID; -- Identity mapping back
COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        p_GeneratedID := -1;
ROLLBACK;
RAISE;
END;




create or replace NONEDITIONABLE PROCEDURE login(
    p_userid IN VARCHAR2,
    p_password_hash OUT VARCHAR2,
    p_role OUT VARCHAR2,
    p_username OUT VARCHAR2,
    p_status OUT VARCHAR2 --
)
AS
BEGIN
    -- Fetch password, role, name, and status
SELECT PASSWORD, ROLE, USER_NAME, STATUS
INTO p_password_hash, p_role, p_username, p_status
FROM COURT_USER
WHERE USER_ID = p_userid;

EXCEPTION
    WHEN NO_DATA_FOUND THEN
        p_password_hash := NULL;
        p_role := 'FAILED';
        p_username := NULL;
        p_status := NULL;
WHEN OTHERS THEN
        p_password_hash := NULL;
        p_role := 'FAILED';
        p_username := NULL;
        p_status := NULL;
END;




create or replace NONEDITIONABLE PROCEDURE manage_user_status_procedure (
    p_user_id IN VARCHAR2,
    p_action IN VARCHAR2, -- 'FETCH' ya 'TOGGLE'
    p_user_name OUT VARCHAR2,
    p_role OUT VARCHAR2,
    p_current_status OUT VARCHAR2,
    p_result_status OUT VARCHAR2
) AS
BEGIN
    IF p_action = 'FETCH' THEN
        -- Check if user exists and fetch current details
SELECT USER_NAME, ROLE, STATUS
INTO p_user_name, p_role, p_current_status
FROM COURT_USER
WHERE USER_ID = p_user_id;

p_result_status := 'FOUND';

    ELSIF p_action = 'TOGGLE' THEN
        -- Fetch current status first to flip it
SELECT STATUS INTO p_current_status FROM COURT_USER WHERE USER_ID = p_user_id;

-- Flip logic
IF p_current_status = 'Active' THEN
UPDATE COURT_USER SET STATUS = 'Inactive' WHERE USER_ID = p_user_id;
p_result_status := 'UPDATED_TO_INACTIVE';
ELSE
UPDATE COURT_USER SET STATUS = 'Active' WHERE USER_ID = p_user_id;
p_result_status := 'UPDATED_TO_ACTIVE';
END IF;
COMMIT;
END IF;

EXCEPTION
    WHEN NO_DATA_FOUND THEN
        p_result_status := 'USER_NOT_FOUND';
WHEN OTHERS THEN
        p_result_status := 'ERROR';
ROLLBACK;
END;



create or replace NONEDITIONABLE PROCEDURE register_lawyer_sp (
    p_license IN VARCHAR2,
    p_name IN VARCHAR2,
    p_specialization IN VARCHAR2,
    p_firm IN VARCHAR2,
    p_experience IN NUMBER,
    p_status OUT VARCHAR2
) AS
BEGIN
    -- Direct Insertion: Constraints (PK, Regex, Specialization) automatically validate the data
INSERT INTO LAWYER (LicenseNo, LawyerName, Specialization, LawFirm, ExperienceYears)
VALUES (p_license, p_name, p_specialization, p_firm, p_experience);

COMMIT;
p_status := 'SUCCESS';

EXCEPTION
    -- Catch Primary Key (Unique) violation
    WHEN DUP_VAL_ON_INDEX THEN
        p_status := 'DUPLICATE_LICENSE';

    -- Catch Check Constraint violations (Regex or Specialization list)
WHEN OTHERS THEN
        IF SQLCODE = -2290 THEN
            -- -2290 is the error code for CHECK constraint violation
            p_status := 'INVALID_DATA_OR_FORMAT';
ELSE
            p_status := 'DB_ERROR';
END IF;
ROLLBACK;
END;





create or replace NONEDITIONABLE PROCEDURE toggle_lawyer_status_sp (
    p_license IN VARCHAR2,
    p_new_status IN VARCHAR2,
    p_out_msg OUT VARCHAR2
) AS
BEGIN
UPDATE LAWYER
SET STATUS = p_new_status
WHERE LicenseNo = p_license;

COMMIT;
p_out_msg := 'SUCCESS';
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        p_out_msg := 'FAILED';
END;





